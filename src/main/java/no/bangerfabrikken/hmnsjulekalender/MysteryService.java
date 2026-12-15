package no.bangerfabrikken.hmnsjulekalender;

import java.util.List;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Player-facing mystery commands and administrator tools. */
public final class MysteryService {
    private static final String CANONICAL_SOLUTION = "RockThatClock";
    // Worlds may already have persisted the previous built-in text. Upgrade that default,
    // but preserve any different explanation an administrator explicitly configured.
    private static final String LEGACY_DEFAULT_FINALE_TEXT =
        "Det var ingen ukjent person som drepte HMS. RockThatClock var HMS hele tiden, og det påståtte dødsfallet var iscenesatt. Han fikk den gamle HMS-avataren fjernet gjennom en administrativ overføring og lot en HMS-liknende figur bli stående som avledningsspor. Deretter fortsatte han under visningsnavnet RockThatClock, mens operatørnøkkelen 04-17 og de gamle rettighetene fortsatt var aktive. NORDLYS-17 var en kasse som fraktet HMS-navneplaten og operatørnøkkelen ut av HMS HQ. Casinoet delte betalingen for å holde transporten utenfor den vanlige protokollen, og Xapham ble brukt som uvitende mellomledd da han flyttet pakken. Redstone-kretsen kunne stanse veggklokken ved midnatt mens serverloggen fortsatte, og skapte dermed et falskt tidsbilde. Operatørprotokollen viser at HMS og R.K. brukte samme nøkkel, mens CLASSIC-kortet bekrefter at den gamle nøkkelen fortsatt kunne lese historiske logger. R.K. var en operatørkode, ikke navnet på en annen morder. RockThatClock var både personen bak HMS-identiteten og den som planla den iscenesatte døden for å skjule identiteten sin.";
    private static final String DEFAULT_FINALE_TEXT =
        "RockThatClock drepte HMS. Det var ikke en metafor, en profiloverføring eller et administrativt triks: HMS døde den natten. "
            + "RockThatClock var mannen bak HMS-identiteten, og han tok livet av den personen som kunne avsløre hva han hadde gjort. "
            + "I årevis hadde HMS brukt administratorrettighetene som privat politi og personlig hevn. Han teleporterte spillere inn til inspeksjoner uten gyldig grunnlag, gikk gjennom baser og inventar, truet med å stenge tilganger og brukte uklare regler som våpen mot dem han mislikte. "
            + "NerdOmega ble utsatt for gjentatte ugyldige inspeksjoner. Han ble kalt paranoid fordi han dokumenterte dem, men kjernen i anklagene hans var sann. HMS hadde også presset LFPSAS, brukt Xaphams tekniske arbeid uten ordentlig godkjenning og sørget for at klager forsvant i systemet. "
            + "Da en uavhengig gjennomgang av gamle admin- og inspeksjonslogger nærmet seg, skjønte HMS at han kunne miste makten og bli avslørt. RockThatClock valgte å løse problemet ved å drepe HMS – og deretter skjule sin egen forbindelse til ham. "
            + "Han arrangerte åstedet, brukte stedfortrederfiguren til å skape et falskt inntrykk av dødsfallet og manipulerte tidslinjen med den stoppede veggklokken. NORDLYS-17-forsendelsen flyttet bort gjenstander og dokumenter som kunne knytte ham til HMS. Xapham ble brukt som uvitende mellomledd. "
            + "Nøkkel 04-17, R.K.-merkingen og operatørprotokollen viser forbindelsen mellom HMS-systemet og den nye identiteten. De beviser ikke drapet hver for seg; det er helheten, tidslinjen og RockThatClocks egne motsigelser som feller ham. "
            + "Proxmiozz visste at HMS misbrukte makten, men lot det fortsette fordi det var enklere – og fordi han selv brukte politimakten til å true, dekke over og rydde opp etter egne handlinger. Rakettene mot HMS HQ var ikke en uskyldig inspeksjon. "
            + "NerdOmega hadde rett om korrupsjonen, men ikke alle teoriene hans var riktige. LFPSAS sin observasjon hjalp med å avgrense hendelsesforløpet uten at hun kunne identifisere noen. Xapham leverte den tekniske forbindelsen han først ikke våget å stå for. "
            + "I den siste konfrontasjonen innrømmer RockThatClock at han drepte HMS. Han ber ikke om tilgivelse. Han mener HMS måtte stoppes, men mener fortsatt at måten HMS styrte serveren på var nødvendig. Han drepte mannen – ikke ideologien. Og han forsøkte å beholde begge deler: makten og retten til å bestemme hvem som fortjente den.";

    private record EvidenceLink(
        String id, String first, String second, String title, String question,
        String optionA, String optionB, String optionC, String correct, String finding, String wrongHint
    ) {}

    private static final List<EvidenceLink> REQUIRED_LINKS = List.of(
        new EvidenceLink("time", "hms_logg", "vitne_notat", "Vitnet og tidsrommet",
            "Loggen viser aktivitet, og LFPSAS så lys og en skikkelse. Hva kan dette fastslå?",
            "Vitnet identifiserte morderen.", "Kildene avgrenser et tidsrom, men gir ikke et sikkert minutt eller et ansikt.",
            "Systemloggen viser nøyaktig dødstid.", "b",
            "Riktig. Du har et tidsrom, ikke en identifikasjon.",
            "LFPSAS så ikke ansiktet. Skill observasjon fra konklusjon."),
        new EvidenceLink("cargo_route", "leveranse", "sjopiratskip_manifest", "Pakken og manifestet",
            "Kvitteringen og manifestet har samme vekt og blå tauende. Hva støtter dette?",
            "Det er sannsynligvis samme forsendelse.", "Det er umulig å vite om pakkene henger sammen.",
            "Manifestet beviser hvem som bestilte.", "a",
            "Riktig. To fysiske kjennetegn knytter dokumentene sammen, men ikke mottakeren.",
            "Sammenlign vekt og emballasje, ikke antakelser om bestiller."),
        new EvidenceLink("hidden_payment", "sjopiratskip_manifest", "casino_regnskap", "Betalingen bak lasten",
            "Manifestet ber om at lasten holdes utenfor vanlig mottak. Regnskapet viser delbetalinger og R.K. Hva vet vi?",
            "R.K. er morderen.", "Betalingen knytter seg til skjult transport, men R.K. er ikke et sikkert navn.",
            "Casinoet eide pakken.", "b",
            "Riktig. Du har dokumentert tildekking, ikke identiteten til mottakeren.",
            "Ikke gjør en kode om til et navn uten støtte."),
        new EvidenceLink("clock_calibration", "hms_logg", "clockwork_note", "Klokken som kunne lyve",
            "Loggen og kalibreringslappen viser samme merke. Hva kan kretsen gjøre?",
            "Den kan stanse veggklokken mens serverloggen fortsetter.", "Den kan slette serverloggen.",
            "Den identifiserer den som sto ved åstedet.", "a",
            "Riktig. Den forklarer tidsavviket, men ikke hvem som brukte kretsen.",
            "Metoden er ikke det samme som personen som brukte den."),
        new EvidenceLink("identity_alias", "clockwork_note", "operator_ledger", "Den gamle nøkkelen",
            "R.K.-merket går igjen ved klokkemekanismen og nøkkel 04-17. Protokollen viser HMS og profiloverføring. Hva peker helheten mot?",
            "Det beviser alene drapet.", "Det peker mot at HMS-nøkkelen ble videreført under RockThatClock-identiteten, men tilståelsen må fortsatt komme.",
            "R.K. er en tilfeldig regnskapskode uten teknisk forbindelse.", "b",
            "Riktig. Du har et sterkt identitetsspor, men ikke selve tilståelsen.",
            "Koble merket og nøkkelsporet, men ikke forveksle spor med tilståelse.")
    );

    private MysteryService() {}

    public static int open(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        ensureCanonicalFinale(MysterySavedData.get(player.serverLevel()));
        boolean wasAlreadyActive = JulModeService.isActive(player);
        boolean newlyOpened = JulModeService.enter(player);
        if (!newlyOpened && !wasAlreadyActive) {
            source.sendFailure(Component.literal(
                "§cKunne ikke starte mysterimodusen. Inventaret ditt ble ikke endret; prøv igjen eller kontakt en administrator."));
            return 0;
        }
        if (newlyOpened) {
            VirtualEvidenceService.sync(player, true);
            source.sendSuccess(() -> Component.literal(
                "§c§lJULEMYSTERIET: HVEM DREPTE HMS?\n"
                    + "§fHMS er funnet død på kontoret sitt. Finn ut hva som skjedde.\n"
                    + "§eStart ved åstedet i fjerde etasje på HMS HQ.\n"
                    + "§7Skriv /jul luke for oppgaven eller /jul hjelp for kommandoer."),
                false);
        } else {
            source.sendSuccess(() -> Component.literal(
                "§7Etterforskningen er allerede aktiv. Skriv /jul luke for neste oppgave."),
                false);
        }
        // Re-show the current task and any unanswered deduction prompts whenever
        // the player opens /jul again, including after reconnecting or missing chat.
        EasyNpcIntegration.notifyNextObjective(player);
        notifyAvailableDeductions(player);
        return 1;
    }

    public static int leave(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        VirtualEvidenceService.clear(player);
        JulModeService.leave(player);
        source.sendSuccess(() -> Component.literal(
            "§7Du har avsluttet mysterimodusen. Midlertidige spor er fjernet fra din visning, og mappen er lagret."),
            false);
        return 1;
    }

    /** Admin-only reset of one online player's investigation. World clues and the global finale are preserved. */
    public static int adminResetPlayer(CommandSourceStack source, ServerPlayer target) {
        if (target == null) {
            source.sendFailure(Component.literal("§cFant ikke spilleren som skal nullstilles."));
            return 0;
        }

        VirtualEvidenceService.clear(target);
        JulModeService.leave(target);
        MysterySavedData.get(target.serverLevel()).resetPlayerProgress(target);

        String playerName = target.getGameProfile().getName();
        target.displayClientMessage(Component.literal(
            "§cEtterforskningen din er nullstilt av en administrator. Skriv §f/jul §cfor å starte på nytt."), false);
        source.sendSuccess(() -> Component.literal(
            "§aNullstilte etterforskningen til §f" + playerName
                + "§a. Bevisplasseringene i verden og den globale fasiten er beholdt."),
            false);
        return 1;
    }

    private static final String[][] REQUIRED_DELIVERIES = {
        {"nerdomega", "hms_logg"},
        {"proximozz", "cell_report"},
        {"lfpsas", "vitne_notat"},
        {"xapham", "skisse"},
        {"xapham", "leveranse"},
        {"proximozz", "sjopiratskip_manifest"},
        {"nerdomega", "casino_regnskap"},
        {"nerdomega", "clockwork_note"},
        {"hms", "operator_ledger"},
        {"hms", "melding"}
    };

    private static int completedDeliveryCount(MysterySavedData data, ServerPlayer player) {
        int count = 0;
        for (String[] delivery : REQUIRED_DELIVERIES) {
            if (data.hasEvidenceDelivery(player, delivery[0], delivery[1])) count++;
        }
        return count;
    }

    private static String linkKey(String first, String second) {
        return first.compareTo(second) < 0 ? first + ":" + second : second + ":" + first;
    }

    private static EvidenceLink requiredLink(String first, String second) {
        String key = linkKey(first, second);
        return REQUIRED_LINKS.stream()
            .filter(link -> linkKey(link.first(), link.second()).equals(key))
            .findFirst().orElse(null);
    }

    private static int completedLinkCount(MysterySavedData data, ServerPlayer player) {
        int count = 0;
        for (EvidenceLink link : REQUIRED_LINKS) {
            if (data.hasEvidenceConnection(player, link.first(), link.second())) count++;
        }
        return count;
    }

    /** Presents any evidence comparisons the player can now reason through. */
    public static void notifyAvailableDeductions(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        for (EvidenceLink link : REQUIRED_LINKS) {
            if (data.hasEvidence(player, link.first()) && data.hasEvidence(player, link.second())
                && !data.hasEvidenceConnection(player, link.first(), link.second())) {
                sendDeductionChallenge(player, link);
            }
        }
    }

    private static void sendDeductionChallenge(ServerPlayer player, EvidenceLink link) {
        player.displayClientMessage(Component.literal(
            "§6§lETTERFORSKNING – " + link.title()
                + "\n§f" + link.question()
                + "\n§eVelg den forklaringen som faktisk støttes av bevisene:"), false);
        player.displayClientMessage(deductionChoice(link, "a", "A", link.optionA()), false);
        player.displayClientMessage(deductionChoice(link, "b", "B", link.optionB()), false);
        player.displayClientMessage(deductionChoice(link, "c", "C", link.optionC()), false);
    }

    private static Component deductionChoice(EvidenceLink link, String choice, String letter, String answer) {
        return Component.literal("§e[" + letter + "] §f" + answer)
            .withStyle(style -> style.withClickEvent(new ClickEvent(
                ClickEvent.Action.RUN_COMMAND, "/jul sak velg " + link.id() + " " + choice)));
    }

    /** A clickable case-board choice replaces the old manual /jul koble command. */
    public static int answerDeduction(CommandSourceStack source, String deductionId, String choice) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Dette må besvares av en spiller."));
            return 0;
        }
        if (!JulModeService.isActive(player)) {
            source.sendFailure(Component.literal("Start etterforskningen med /jul først."));
            return 0;
        }
        EvidenceLink link = REQUIRED_LINKS.stream()
            .filter(candidate -> candidate.id().equalsIgnoreCase(deductionId))
            .findFirst().orElse(null);
        if (link == null) {
            source.sendFailure(Component.literal("Dette spørsmålet finnes ikke lenger i saksoversikten."));
            return 0;
        }

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasEvidence(player, link.first()) || !data.hasEvidence(player, link.second())) {
            source.sendFailure(Component.literal("Du trenger begge dokumentene før du kan vurdere denne sammenhengen."));
            return 0;
        }
        if (data.hasEvidenceConnection(player, link.first(), link.second())) {
            source.sendSuccess(() -> Component.literal("§7Denne delen av saken er allerede avklart."), false);
            return 1;
        }

        String selected = choice.toLowerCase(Locale.ROOT);
        if (!selected.equals(link.correct())) {
            player.displayClientMessage(Component.literal(
                "§cIkke helt. §7" + link.wrongHint()
                    + "\n§7Les dokumentene en gang til, og prøv en annen forklaring."), false);
            sendDeductionChallenge(player, link);
            return 1;
        }

        int previousChapter = EasyNpcIntegration.chapterFor(player);
        data.recordEvidenceConnection(player, link.first(), link.second());
        EasyNpcIntegration.notifyDeductionReactions(player);
        player.displayClientMessage(Component.literal(
            "§a§lDU HAR AVDEKKET EN SAMMENHENG"
                + "\n§f" + link.title()
                + "\n§7" + link.finding()
                + "\n\n§fDette er et viktig spor – men det er ikke hele forklaringen."), false);
        EasyNpcIntegration.notifyChapterAdvance(player, previousChapter);
        VirtualEvidenceService.sync(player, true);
        EasyNpcIntegration.notifyNextObjective(player);
        return 1;
    }

    public static int status(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        int found = (int) data.evidenceFor(player).stream()
            .filter(id -> List.of("hms_logg","cell_report","vitne_notat","skisse","leveranse",
                "sjopiratskip_manifest","casino_regnskap","clockwork_note","operator_ledger","melding").contains(id)).count();
        int bells = gardenBellCount(data, player);
        source.sendSuccess(() -> Component.literal(
            "§c§lJULEMYSTERIET §8» §f" + (JulModeService.isActive(player) ? "Aktivt" : "Ikke aktivt")
                + "\n§7Akt: §f" + EasyNpcIntegration.chapterFor(player) + "§7/§f6"
                + "\n§7Kjernebevis: §f" + found + "§7/§f10"
                + " §8| §7Leveringer: §f" + completedDeliveryCount(data, player) + "§7/§f10"
                + "\n§7Sammenhenger: §f" + completedLinkCount(data, player) + "§7/§f5"
                + (bells > 0 ? "\n§dValgfrie julebjeller: §f" + bells + "§7/§f3" : "")
                + "\n§7Skriv §f/jul luke §7for neste oppgave eller §f/jul sak §7for saksoversikten."),
            false);
        return 1;
    }

    /** Shows the current advent episode, its cliffhanger and the next opening date. */
    public static int showEpisode(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Julekalenderen må åpnes av en spiller."));
            return 0;
        }
        if (!JulModeService.isActive(player)) {
            source.sendFailure(Component.literal("Start etterforskningen med /jul først."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        int episode = EasyNpcIntegration.chapterFor(player);
        String title = EasyNpcIntegration.episodeTitle(episode);
        StringBuilder message = new StringBuilder("§c§lJULEKALENDEREN – HVEM DREPTE HMS?\n");
        message.append("§6§lKAPITTEL ").append(episode).append(" AV 6 §8» §f").append(title).append("\n");
        message.append("§7Status: §aEtterforskningen er åpen.\n")
            .append("§eNeste oppgave: §f").append(EasyNpcIntegration.objectiveFor(player));
        if (data.hasInterview(player, "lfpsas_topic_5")) {
            message.append("\n\n§d§lVALGFRITT JULEOPPDRAG §8» §fHjelp LFPSAS med å finne julebjellene: ")
                .append(gardenBellCount(data, player)).append("/3 funnet.");
        }
        message.append("\n\n§8Alle kapitler og fasiten kan fullføres samme dag. Bruk /jul tips hvis du står fast, eller /jul koordinater for nøyaktig søkepunkt.");
        source.sendSuccess(() -> Component.literal(message.toString()), false);
        return 1;
    }

    private static int gardenBellCount(MysterySavedData data, ServerPlayer player) {
        int count = 0;
        for (String id : List.of("julebjelle_1", "julebjelle_2", "julebjelle_3")) {
            if (data.hasEvidence(player, id)) count++;
        }
        return count;
    }

    /** Shows the exact placement of the next currently available main clue, if configured. */
    public static int showNextCoordinates(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Koordinater kan bare vises for en spiller."));
            return 0;
        }
        if (!JulModeService.isActive(player)) {
            source.sendFailure(Component.literal("Start etterforskningen med /jul først."));
            return 0;
        }

        String evidenceId = EasyNpcIntegration.nextEvidenceIdFor(player);
        if (evidenceId == null) {
            source.sendSuccess(() -> Component.literal(
                "§6§lINGET NYTT SØKEPUNKT §8» §f" + EasyNpcIntegration.objectiveFor(player)
                    + "\n§7Du har enten funnet neste dokument allerede, eller må levere et bevis/løse en deduksjon først."),
                false);
            return 1;
        }

        EvidenceCatalog.Evidence evidence = EvidenceCatalog.get(evidenceId).orElse(null);
        if (evidence == null) return 0;
        MysterySavedData.EvidencePlacement placement =
            MysterySavedData.get(player.serverLevel()).evidencePlacement(evidenceId);
        if (placement == null) {
            source.sendFailure(Component.literal(
                "§cNeste bevis er §f" + evidence.title() + "§c ved " + evidence.location()
                    + ", men administrator har ikke plassert det ennå. Be arrangøren kjøre /jul admin setup."));
            return 0;
        }

        BlockPos pos = placement.displayPosition();
        String method = placement.isBuried()
            ? "Grav opp akkurat denne dekkblokken med en spade. En personlig cache vises i hullet."
            : "Se etter den midlertidige kisten over ankerblokken. Den vises bare i /jul; høyreklikk den.";
        source.sendSuccess(() -> Component.literal(
            "§6§lNESTE SØKEPUNKT §8» §f" + evidence.title()
                + "\n§7Sted: §f" + evidence.location()
                + "\n§7Koordinater: §e" + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                + "\n§7Dimensjon: §f" + placement.dimension()
                + "\n§7" + method
                + "\n§8Når du har funnet dokumentet, les det og følg NESTE STEG i boka."),
            false);
        return 1;
    }

    /** Gives one contextual nudge without revealing the answer or exact clue location. */
    public static int tips(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Tips kan bare vises til en spiller."));
            return 0;
        }
        if (!JulModeService.isActive(player)) {
            source.sendFailure(Component.literal("Start etterforskningen med /jul først."));
            return 0;
        }
        String objective = EasyNpcIntegration.objectiveFor(player);
        player.displayClientMessage(Component.literal(
            "§e§lETTERFORSKNINGSTIPS §8» §f" + objective
                + " §8| §7Trenger du et mer konkret søkepunkt? Bruk /jul koordinater."),
            false);
        return 1;
    }

    public static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
            "§c§lJulemysteriet §8| §f/jul §7starter etterforskningen"
                + "\n§f/jul bevis §7viser mappen"
                + "\n§f/jul bevis <id> §7leser et funnet bevis"
                + "\n§f/jul luke §7viser hvilket kapittel du er på og neste oppgave"
                + "\n§f/jul koordinater §7viser nøyaktig plassering av neste tilgjengelige hovedbevis"
                + "\n§f/jul sak §7viser hva sporene samlet forteller"
                + "\n§7Når to relevante dokumenter er funnet, får du et spørsmål i chatten. Klikk på forklaringen du mener stemmer. Hvis du gikk glipp av spørsmålet, bruk §f/jul sak §7for å få det vist på nytt."
                + "\n§f/jul teori <navn> <begrunnelse> §7leverer din endelige anklage når saken er komplett"
                + "\n§f/jul status §7viser fremdrift"
                + "\n§f/jul leave §7avslutter modusen og fjerner dine midlertidige spor (mappen beholdes)"),
            false);
        return 1;
    }

    public static int listEvidence(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Etterforskningsmappen kan bare åpnes av en spiller."));
            return 0;
        }
        Set<String> found = MysterySavedData.get(player.serverLevel()).evidenceFor(player);
        if (found.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                "§6§lETTERFORSKNINGSMAPPEN\n§7Du har ikke registrert noen bevis ennå. "
                    + "Start hos Proxmiozz på politistasjonen. Han ber deg finne vaktlisten på stasjonen og legge den fram for ham. Først etterpå låses vedlikeholdsloggen ved HMS HQ opp."),
                false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("§6§lETTERFORSKNINGSMAPPEN §8(" + found.size() + ")"), false);
        for (String id : found) {
            EvidenceCatalog.get(id).ifPresent(evidence -> source.sendSuccess(() ->
                Component.literal("§e• §f" + evidence.title() + " §8— §7/jul bevis " + id), false));
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        source.sendSuccess(() -> Component.literal(
            "§7Les hvert bevis med §f/jul bevis <id>§7. Bevis som er lagt fram for en NPC, blir værende i mappen."),
            false);
        for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.all()) {
            if (data.hasEvidence(player, evidence.id())) {
                Set<String> deliveries = data.evidenceDeliveriesFor(player);
                String seenBy = deliveries.stream()
                    .filter(key -> key.endsWith(":" + evidence.id()))
                    .map(key -> key.substring(0, key.indexOf(':')))
                    .map(EasyNpcIntegration::displayNameForCommand)
                    .sorted().reduce((a, b) -> a + ", " + b).orElse("Ingen ennå");
                source.sendSuccess(() -> Component.literal(
                    "§8  " + evidence.title() + " – framlagt for: §7" + seenBy), false);
            }
        }
        return 1;
    }

    public static int showEvidence(CommandSourceStack source, String id) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Etterforskningsmappen kan bare åpnes av en spiller."));
            return 0;
        }
        if (!MysterySavedData.get(player.serverLevel()).hasEvidence(player, id)) {
            source.sendFailure(Component.literal("§cDu har ikke funnet dette beviset."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        return EvidenceCatalog.get(id).map(evidence -> {
            String presentedTo = data.evidenceDeliveriesFor(player).stream()
                .filter(key -> key.endsWith(":" + evidence.id()))
                .map(key -> key.substring(0, key.indexOf(':')))
                .map(EasyNpcIntegration::displayNameForCommand)
                .sorted().reduce((a, b) -> a + ", " + b).orElse("Ikke vist ennå");
            source.sendSuccess(() -> Component.literal(
                "§6§lBEVIS: " + evidence.title()
                    + "\n§8Funnet ved: §7" + evidence.location()
                    + "\n§8Legges fram for: §7" + evidence.recipients()
                    + "\n§8Allerede framlagt for: §7" + presentedTo
                    + "\n\n§f" + evidence.description()
                    + "\n\n§aHva dette viser: §f" + evidence.finding()
                    + "\n§cHva det ikke beviser: §f" + evidence.limitation()
                    + "\n§bSammenlign med: §f" + evidence.crossCheck()
                    + "\n\n§aNeste steg: §f" + evidence.nextStep()),
                false);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("Ukjent bevis-ID."));
            return 0;
        });
    }

    public static int adminEvidenceList(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        MysterySavedData data = MysterySavedData.get(level);
        source.sendSuccess(() -> Component.literal("§6§lBEVISPLASSERINGER"), false);
        for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.all()) {
            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidence.id());
            boolean placed = placement != null;
            String mode = placed ? placement.mode() : "ikke plassert";
            String clueType = evidence.id().startsWith("bonus_") ? "§8[ELDRE SIDESPOR] "
                : evidence.id().startsWith("julebjelle_") ? "§d[VALGFRITT] " : "§6[HOVEDSPOR] ";
            String position = placed
                ? placement.anchor().getX() + " " + placement.anchor().getY() + " " + placement.anchor().getZ()
                    + " §8(" + placement.dimension() + ")"
                : "ingen koordinater";
            source.sendSuccess(() -> Component.literal(
                clueType + (placed ? "§a[REGISTRERT] " : "§c[MANGLER] ") + "§f" + evidence.id()
                    + " §8— §7" + evidence.title() + " §8(" + mode + ") §7" + position),
                false);
        }
        source.sendSuccess(() -> Component.literal(
            "§7For §fsurface§7: se på en solid støtteblokk med luft rett over og bruk §f/jul admin evidence place <id> surface§7. "
                + "En midlertidig kiste vises over støtten for spillere som har låst opp sporet. "
                + "For §fburied§7: se på en egnet jord-/sand-/snøblokk og bruk §f/jul admin evidence place <id> buried§7. "
                + "Spilleren graver opp akkurat denne blokken med spade; en personlig kiste vises i hullet. Ingen permanent beviskiste eller item frame plasseres."),
            false);
        return 1;
    }

    /** Returns a setup warning when a saved clue placement is no longer usable. */
    private static String evidencePlacementProblem(
        CommandSourceStack source, MysterySavedData data, MysterySavedData.EvidencePlacement placement) {
        ServerLevel targetLevel = null;
        for (ServerLevel candidate : source.getServer().getAllLevels()) {
            if (candidate.dimension().location().toString().equals(placement.dimension())) {
                targetLevel = candidate;
                break;
            }
        }
        if (targetLevel == null) return "dimensjonen er ikke tilgjengelig";
        BlockPos anchor = placement.anchor();
        BlockPos marker = placement.displayPosition();
        if (!targetLevel.hasChunkAt(anchor) || !targetLevel.hasChunkAt(marker)) {
            return "chunken er ikke lastet – reis dit og kjør kontrollen igjen";
        }
        Set<BlockPos> props = data.mysteryPropsIn(placement.dimension());
        if (props.contains(anchor) || props.contains(marker)) return "kolliderer med en registrert mysteriprop";
        String evidenceId = evidenceIdForPlacement(data, placement);
        if (data.hasOtherEvidenceAtMarker(evidenceId, placement.dimension(), marker)) {
            return "markørposisjonen overlapper et annet bevis";
        }
        if ("surface".equalsIgnoreCase(placement.mode())) {
            if (targetLevel.getBlockState(anchor).isAir()
                || targetLevel.getBlockState(anchor).getCollisionShape(targetLevel, anchor).isEmpty()) {
                return "støtteblokken mangler eller har ingen kollisjon";
            }
            if (!targetLevel.getBlockState(marker).isAir()) return "markørplassen over støtteblokken er blokkert";
        } else if ("buried".equalsIgnoreCase(placement.mode())) {
            if (!ClaimAccessService.isSupportedBuriedCover(targetLevel.getBlockState(anchor))) {
                return "dekkblokken er ikke lenger en støttet jord-/sand-/snøblokk";
            }
            if (!targetLevel.getBlockState(anchor.above()).isAir()) return "det er ikke luft over dekkblokken";
            if (data.hasOverlappingBuriedSearchArea(evidenceId, placement.dimension(), anchor)) {
                return "søkesonen overlapper et annet nedgravd bevis";
            }
        } else {
            return "ukjent plasseringstype: " + placement.mode();
        }
        return null;
    }

    private static String evidenceIdForPlacement(
        MysterySavedData data, MysterySavedData.EvidencePlacement placement) {
        return data.evidencePlacements().entrySet().stream()
            .filter(entry -> entry.getValue().equals(placement))
            .map(Map.Entry::getKey).findFirst().orElse("");
    }

    /** Audits missing and invalid clue placements before a player reaches them. */
    public static int adminSetupCheck(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        List<EvidenceCatalog.Evidence> mainEvidence = EvidenceCatalog.storyEvidence();
        int valid = 0;
        int invalid = 0;
        source.sendSuccess(() -> Component.literal("§6§lJULEMYSTERIET – OPPSETTSKONTROLL §8(" + mainEvidence.size() + " hovedbevis)"), false);
        for (EvidenceCatalog.Evidence evidence : mainEvidence) {
            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidence.id());
            if (placement == null) {
                source.sendSuccess(() -> Component.literal("§c[MANGLER] §f" + evidence.id() + " §8— §7" + evidence.title()
                    + " §8| §7/jul admin evidence place " + evidence.id() + " surface"), false);
            } else {
                BlockPos pos = placement.anchor();
                String problem = evidencePlacementProblem(source, data, placement);
                if (problem == null) {
                    valid++;
                    source.sendSuccess(() -> Component.literal("§a[OK] §f" + evidence.id() + " §8— §7"
                        + placement.mode() + " §8| §7" + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                        + " §8(" + placement.dimension() + ")"), false);
                } else {
                    invalid++;
                    source.sendSuccess(() -> Component.literal("§c[UGYLDIG] §f" + evidence.id() + " §8— §7"
                        + problem + " §8| §7/jul admin evidence place " + evidence.id() + " " + placement.mode()), false);
                }
            }
        }
        final int validCount = valid;
        final int invalidCount = invalid;
        source.sendSuccess(() -> Component.literal("§6Hovedbevis gyldige: §f" + validCount + "§7/§f" + mainEvidence.size()
            + (invalidCount > 0 ? " §c– " + invalidCount + " plassering(er) må rettes." : " §a– alle registrerte plasseringer er gyldige.")), false);

        Set<String> boundNpcs = EasyNpcIntegration.boundStoryNpcNames(source.getServer().getAllLevels());
        Map<String, String> requiredNpcs = java.util.Map.of(
            "proximozz", "Proxmiozz", "nerdomega", "NerdOmega", "lfpsas", "LFPSAS",
            "xapham", "Xapham", "hms", "RockThatClock");
        source.sendSuccess(() -> Component.literal("§6§lSAMTALE-NPC-ER"), false);
        int boundCount = 0;
        for (Map.Entry<String, String> npc : requiredNpcs.entrySet()) {
            boolean present = boundNpcs.contains(npc.getKey());
            if (present) boundCount++;
            source.sendSuccess(() -> Component.literal((present ? "§a[OK] " : "§c[MANGLER] ")
                + "§f" + npc.getValue() + (present ? " §8– bundet" : " §8– bind med /jul admin npc bind")), false);
        }
        final int boundNpcCount = boundCount;
        source.sendSuccess(() -> Component.literal("§6NPC-er bundet: §f" + boundNpcCount + "§7/§f5"), false);

        String[] routeScenes = {
            "proxmiozz_office", "nerdomega_bunker", "lfpsas_garden",
            "xapham_serverroom", "rockthatclock_fourth_floor"
        };
        source.sendSuccess(() -> Component.literal("§6§lNPC-RUTER"), false);
        for (String sceneId : routeScenes) {
            int points = data.scenePath(sceneId).size();
            if (points == 0 && "proxmiozz_office".equals(sceneId)) {
                points = data.scenePath("proximozz_office").size(); // legacy spelling
            }
            MysterySavedData.SceneWaypoint legacy = data.sceneWaypoint(sceneId);
            if (legacy == null && "proxmiozz_office".equals(sceneId)) {
                legacy = data.sceneWaypoint("proximozz_office");
            }
            final int routePointCount = points;
            final boolean hasLegacy = legacy != null;
            source.sendSuccess(() -> Component.literal("§7" + sceneId + ": "
                + (routePointCount > 0 ? "§a" + routePointCount + " path-punkt(er)"
                    : hasLegacy ? "§eeldre enkelt-veipunkt" : "§8ikke satt opp")), false);
        }
        List<MysterySavedData.ScenePathNode> cityPath = data.scenePath("proximozz_city");
        int cityPathPoints = cityPath.size();
        boolean shipStopReady = cityPathPoints >= 1 && !cityPath.get(0).instruction().isBlank();
        boolean casinoStopReady = cityPathPoints >= 3 && !cityPath.get(2).instruction().isBlank();
        boolean cityPathSameDimension = cityPath.isEmpty()
            || cityPath.stream().allMatch(node -> node.dimension().equals(cityPath.get(0).dimension()));
        source.sendSuccess(() -> Component.literal("§7proximozz_city: "
            + (cityPathPoints >= 4 ? "§a" + cityPathPoints + "/10 punkter" : "§e" + cityPathPoints + "/10 punkter – trenger minst fire")
            + (shipStopReady ? " §a| stopp ved skip OK" : " §c| mangler stopptekst på punkt 1")
            + (casinoStopReady ? " §a| stopp ved casino OK" : " §c| mangler stopptekst på punkt 3")
            + (cityPathSameDimension ? "" : " §c| punktene er i ulike dimensjoner")), false);
        source.sendSuccess(() -> Component.literal("§6Registrerte mysteriprops: §f" + data.mysteryPropCount()
            + " §8| §7skjules for spillere uten /jul. Bruk /jul admin prop list for oversikt."), false);
        source.sendSuccess(() -> Component.literal("§6Registrerte dører/porter: §f" + data.mysteryDoorCount()
            + " §8| §7VIKTIG: Spillere i /jul kan bare åpne registrerte dører/falluker/porter. Registrer alle som trengs i historien med §f/jul admin door add§7, også uten NPC-ruter."), false);
        source.sendSuccess(() -> Component.literal("§7Bruk §f/jul admin evidence list §7for alle funn og §f/jul admin guide §7for full oppsettsrekkefølge."), false);
        return validCount == mainEvidence.size() && invalidCount == 0 && boundNpcCount == requiredNpcs.size() ? 1 : 0;
    }

    /** Prints the recommended administrator setup sequence and route IDs. */
    public static int adminSetupGuide(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§6§lENKEL OPPSKRIFT – HVEM DREPTE HMS?\n"
            + "§eOBLIGATORISK – 4 STEG\n"
            + "§e1. §fOpprett og bind de fem samtale-NPC-ene med §7/jul admin npc bind-nearest§f.\n"
            + "§e2. §fPlasser de ti obligatoriske kjernebevisene som virtuelle funn. Se på en støtteblokk og bruk §7/jul admin evidence place <id> surface§f, eller velg en egnet jord-/sandblokk for §7buried§f. Ingen permanente item frames eller beviskister skal brukes.\n"
            + "§e3. §fBygg scenedekor av gjennomtrengelige Minecraft-blokker og registrer dem med §7/jul admin prop add§f. Bind stille Easy NPC-modeller med §7/jul admin npc bind-prop <targets>§f.\n"
            + "§e4. §fKjør §7/jul admin setup§f og test hele historien med en vanlig spillerkonto før arrangementet.\n\n"
            + "§6VALGFRITT – MER LIV I VERDENEN\n"
            + "§7NPC-ruter er bare en visuell bonus. Hvis du vil at NPC-ene skal gå foran spillerne, bruk §f/jul admin npc path start <scene>§7, stå på hvert punkt og bruk §f/jul admin npc path add <scene>§7. Hopp over dette hvis du vil ha enklest mulig oppsett.\n"
            + "§7Viktig: Spillere i /jul kan bare åpne dører/falluker/porter som er registrert med §f/jul admin door add§7. Registrer alle dører som trengs for å utforske historien, også når NPC-rutene er slått av. NPC-rutene bruker den samme listen og åpner registrerte dører automatisk. Proxmiozz sin tur til sjørøverskipet og casinoet kan også tas på egen hånd.\n"
            + "§7De tre julebjellene hos LFPSAS er valgfrie. De påvirker ikke hovedhistorien.\n\n"
            + "§6FASITEN\n"
            + "§7Løsningen er konfigurert privat. §f/jul admin fasit§7 viser status. §f/jul admin fasit reveal§7 publiserer fasiten når etterforskningen er ferdig.\n"
            + "§8Scene-ID-er hvis du bruker valgfrie ruter: proxmiozz_office, nerdomega_bunker, lfpsas_garden, xapham_serverroom, rockthatclock_fourth_floor, proximozz_city\n"
            + "§8Viktig: bevis vises som midlertidige, spiller-spesifikke kister. Props skjules for alle som ikke er i /jul. Registrer bare props uten kollisjon og uten block entity."), false);
        source.sendSuccess(() -> Component.literal("§6§lDE TI OBLIGATORISKE KJERNEBEVISENE"), false);
        for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.storyEvidence()) {
            source.sendSuccess(() -> Component.literal("§f" + evidence.id() + " §8– §7" + evidence.title()
                + " §8| §7/jul admin evidence place " + evidence.id() + " surface"), false);
        }
        source.sendSuccess(() -> Component.literal(
            "§7Bruk §fburied §7i stedet for §fsurface §7for nedgravde funn. Julebjellene er valgfrie og trenger ikke plasseres for at saken skal kunne fullføres."), false);
        return 1;
    }

    public static int adminPlaceEvidence(CommandSourceStack source, String id) {
        return adminPlaceEvidence(source, id, "surface");
    }

    /**
     * Registers a clue anchor. Both surface and buried clues use temporary, player-specific
     * chest block overlays; no permanent item frame or chest is placed in the world.
     */
    public static int adminPlaceEvidence(CommandSourceStack source, String id, String requestedMode) {
        String mode = requestedMode == null ? "surface" : requestedMode.toLowerCase(Locale.ROOT);
        if (!mode.equals("surface") && !mode.equals("buried")) {
            source.sendFailure(Component.literal("§cBruk §fsurface §cellers §fburied§c."));
            return 0;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå i spillet og se direkte på ankerblokken."));
            return 0;
        }
        EvidenceCatalog.Evidence evidence = EvidenceCatalog.get(id).orElse(null);
        if (evidence == null) {
            source.sendFailure(Component.literal("Ukjent bevis-ID. Bruk §f/jul admin evidence list§c."));
            return 0;
        }

        HitResult hit = player.pick(8.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("Se direkte på en ankerblokk innen åtte blokker."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        BlockPos anchor = blockHit.getBlockPos();
        BlockPos marker = mode.equals("buried") ? anchor : anchor.above();
        if (!level.hasChunkAt(anchor) || !level.hasChunkAt(marker)) {
            source.sendFailure(Component.literal("Chunken er ikke lastet. Gå nærmere og prøv igjen."));
            return 0;
        }
        if (mode.equals("surface")) {
            if (level.getBlockState(anchor).isAir()
                || level.getBlockState(anchor).getCollisionShape(level, anchor).isEmpty()
                || !level.getBlockState(marker).isAir()) {
                source.sendFailure(Component.literal(
                    "§cFor surface: se på en eksisterende støtteblokk med luft rett over. "
                        + "Den virtuelle funnkisten vises i luftblokken over støtten."));
                return 0;
            }
        } else {
            if (!ClaimAccessService.isSupportedBuriedCover(level.getBlockState(anchor))) {
                source.sendFailure(Component.literal(
                    "§cUgyldig dekkblokk. Bruk gressblokk, jord, grov jord, rotfestet jord, podsol, mycel, sand, rød sand, grus eller snø."));
                return 0;
            }
            if (!level.getBlockState(anchor.above()).isAir()) {
                source.sendFailure(Component.literal("§cDet må være luft rett over dekkblokken."));
                return 0;
            }
        }

        MysterySavedData data = MysterySavedData.get(level);
        String dimension = level.dimension().location().toString();
        Set<BlockPos> registeredProps = data.mysteryPropsIn(dimension);
        if (registeredProps.contains(anchor) || registeredProps.contains(marker)) {
            source.sendFailure(Component.literal(
                "§cDenne plasseringen kolliderer med en registrert mysteriprop. Fjern eller flytt propen først."));
            return 0;
        }
        if (data.hasOtherEvidenceAtMarker(id, dimension, marker)) {
            source.sendFailure(Component.literal("§cEt annet bevis bruker allerede denne markørposisjonen."));
            return 0;
        }
        if (mode.equals("buried") && data.hasOverlappingBuriedSearchArea(id, dimension, anchor)) {
            source.sendFailure(Component.literal("§cDenne cache-sonen overlapper en annen. Flytt den minst sju blokker unna."));
            return 0;
        }

        UUID legacyFrame = data.evidenceFrame(id);
        if (legacyFrame != null) clearEvidenceFrame(player, legacyFrame);
        data.clearEvidenceFrame(id);
        boolean changed = data.placeEvidence(id, dimension, anchor, mode);
        VirtualEvidenceService.refreshAll(source.getServer().getPlayerList().getPlayers());

        String description = mode.equals("buried")
            ? "Spilleren må grave opp akkurat denne dekkblokken med spade. En virtuell kiste vises i hullet bare for den spilleren."
            : "En virtuell kiste vises i luftblokken over støtten når sporet er låst opp. Den finnes bare for spillere i /jul.";
        source.sendSuccess(() -> Component.literal(
            "§aPlasserte §f" + evidence.title() + " §7(" + id + ") ved §f"
                + anchor.getX() + " " + anchor.getY() + " " + anchor.getZ()
                + " §8[" + dimension + "]§a. " + description
                + (changed ? "" : " §7(Plasseringen var allerede registrert.)")), false);
        return 1;
    }

    private static void clearEvidenceFrame(ServerPlayer player, UUID frameId) {
        if (player == null || frameId == null) return;
        for (ServerLevel level : player.getServer().getAllLevels()) {
            Entity entity = level.getEntity(frameId);
            if (entity instanceof ItemFrame frame) {
                frame.discard();
                return;
            }
        }
    }

    public static int adminRemoveEvidence(CommandSourceStack source, String id) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        UUID frameId = data.evidenceFrame(id);
        if (frameId != null && source.getEntity() instanceof ServerPlayer player) {
            clearEvidenceFrame(player, frameId);
        }
        boolean removed = data.removeEvidencePlacement(id);
        if (removed) {
            VirtualEvidenceService.refreshAll(source.getServer().getPlayerList().getPlayers());
            source.sendSuccess(() -> Component.literal(
                "§aFjernet bevisplasseringen for §f" + id
                    + "§a. Eventuelle virtuelle markører er ryddet opp hos aktive spillere."),
                false);
            return 1;
        }
        source.sendFailure(Component.literal("Ingen plassering funnet for §f" + id + "§c."));
        return 0;
    }

    /** Shows the player's current interpretation of all evidence tracks and cross-checks. */
    public static int showCaseSummary(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Etterforskningsbildet kan bare åpnes av en spiller."));
            return 0;
        }
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        StringBuilder report = new StringBuilder("§6§lSAKSMAPPEN – HVEM DREPTE HMS?\n");
        report.append("§7En samlet rekonstruksjon. Hvert funn har en begrensning; ikke gjør spor om til bevis for mer enn de viser.\n\n");
        report.append("§e§lTIDSLINJE OG KJERNEFUNN\n");
        appendEvidenceState(report,d,player,"hms_logg","Åstedets logg viser aktivitet i fjerde etasje, NORDLYS-17 og en operatøroverføring.");
        appendEvidenceState(report,d,player,"cell_report","NerdOmegas klage ble lukket uten signert kontroll. Proxmiozz lot det skje.");
        appendEvidenceState(report,d,player,"vitne_notat","LFPSAS så lys og en skikkelse, men kunne ikke se ansikt eller fastslå identitet.");
        appendEvidenceState(report,d,player,"skisse","Xaphams skisse viser en senere tegnet servicegangsrute.");
        appendEvidenceState(report,d,player,"leveranse","Kvitteringen beskriver en forseglet pakke på 17,4 kg med blå tauende.");
        appendEvidenceState(report,d,player,"sjopiratskip_manifest","Manifestet har samme vekt og emballasjespor, samt NORDLYS-17.");
        appendEvidenceState(report,d,player,"casino_regnskap","To delbetalinger knyttes til lasten. R.K. er en kode, ikke et sikkert navn.");
        appendEvidenceState(report,d,player,"clockwork_note","Kretsen kunne stoppe veggklokken mens serverloggen fortsatte.");
        appendEvidenceState(report,d,player,"operator_ledger","Nøkkel 04-17 knyttes til HMS og en senere profiloverføring.");
        appendEvidenceState(report,d,player,"melding","Den avbrutte meldingen ber etterforskeren kontrollere det første klokkeslettet.");
        report.append("\n§e§lFEM SAMMENHENGER\n");
        for (EvidenceLink link : REQUIRED_LINKS) {
            boolean done=d.hasEvidenceConnection(player,link.first(),link.second());
            report.append(done ? "§a✓ " : "§7○ ").append("§f").append(link.title()).append("\n");
        }
        report.append("\n§e§lHVA MANGLER?\n");
        if (EasyNpcIntegration.isInvestigationComplete(player)) {
            report.append("§aKjernebevisene og de fem sentrale sammenhengene er på plass.\n")
                .append("§fDu kan nå levere en begrunnet teori med §e/jul teori RockThatClock <begrunnelse>§f. ")
                .append("Fasiten blir ikke avslørt før finalen.");
        } else {
            report.append("§7Neste konkrete handling: §f").append(EasyNpcIntegration.objectiveFor(player));
            report.append("\n§7Bruk §f/jul koordinater §7for neste søkepunkt.");
        }
        source.sendSuccess(() -> Component.literal(report.toString()), false);
        notifyAvailableDeductions(player);
        return 1;
    }

    private static void appendEvidenceState(StringBuilder report, MysterySavedData data,
        ServerPlayer player, String id, String description) {
        report.append(data.hasEvidence(player,id) ? "§a✓ " : "§8○ ")
            .append("§f").append(id).append(" §8– §7").append(description).append("\n");
    }

    public static int showTheory(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Teorien kan bare vises for en spiller."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String theory = data.theoryFor(player);
        String explanation = data.theoryExplanationFor(player);
        if (theory.isBlank()) {
            source.sendSuccess(() -> Component.literal(
                "§6Du har ikke levert noen endelig teori ennå. Fullfør alle bevisoverleveringene, les §f/jul sak§6, og bruk §f/jul teori <navn> <begrunnelse>§6."),
                false);
            return 1;
        }
        if (!data.isFinaleRevealed()) {
            source.sendSuccess(() -> Component.literal(
                "§6§lDIN ENDELIGE TEORI\n§fMistenkt: §e" + theory
                    + "\n§fBegrunnelse: §7" + explanation
                    + "\n\n§7Teorien er lagret. Ingen får vite om den er riktig før administratoren avslører fasiten."),
                false);
            return 1;
        }
        boolean correct = isCorrectTheory(theory, data);
        source.sendSuccess(() -> Component.literal(
            "§6§lDIN TEORI: §f" + theory + "\n§7Begrunnelse: §f" + explanation
                + "\n" + (correct ? "§aDu hadde rett!" : "§cDet var ikke riktig denne gangen.")
                + " §7Fasiten var §f" + data.solutionName() + "§7."),
            false);
        grantFinalReward(player);
        return 1;
    }

    public static int submitTheory(CommandSourceStack source, String suspect, String explanation) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Teorien kan bare leveres av en spiller."));
            return 0;
        }
        String canonical = canonicalSuspect(suspect);
        if (canonical == null) {
            source.sendFailure(Component.literal(
                "§cUkjent navn. Velg Proxmiozz, NerdOmega, LFPSAS, Xapham eller RockThatClock."));
            return 0;
        }
        if (explanation == null || explanation.trim().length() < 12) {
            source.sendFailure(Component.literal(
                "§cSkriv en kort begrunnelse. Forklar hvordan tilgang, tidslinje, forflytning, pengesporet og operatøridentiteten støtter anklagen din."));
            return 0;
        }
        if (!JulModeService.isActive(player)) {
            source.sendFailure(Component.literal("§cStart etterforskningen med /jul før du leverer teorien."));
            return 0;
        }
        if (EasyNpcIntegration.chapterFor(player) < 6) {
            source.sendFailure(Component.literal(
                "§cDen siste konfrontasjonen er ikke åpnet ennå. Følg tidslinjen og oppsøk RockThatClock når kjernebevisene er på plass."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!EasyNpcIntegration.isInvestigationComplete(player)) {
            source.sendFailure(Component.literal(
                "§cDu er ikke ferdig med etterforskningen. Du trenger de ti kjernebevisene, ti leveringer og fem sentrale sammenhenger før du kan levere en endelig teori."));
            source.sendSuccess(() -> Component.literal(
                "§7Neste steg: §f" + EasyNpcIntegration.objectiveFor(player)
                    + "\n§7Skriv §f/jul sak §7for å se hva du har funnet ut så langt."),
                false);
            return 0;
        }
        data.setTheory(player, canonical, explanation.trim());
        if (data.isFinaleRevealed()) {
            boolean correct = isCorrectTheory(canonical, data);
            source.sendSuccess(() -> Component.literal(
                "§6Teorien din er registrert: §f" + canonical + ". "
                    + (correct ? "§aDet var riktig!" : "§cDet var ikke riktig.")
                    + " §7Fasiten var §f" + data.solutionName() + "§7."),
                false);
            grantFinalReward(player);
        } else {
            source.sendSuccess(() -> Component.literal(
                "§aDen endelige teorien din er registrert: §f" + canonical
                    + "\n§7Begrunnelsen er lagret i etterforskningsmappen."
                    + "\n§7Du får vite om teorien er riktig når administratoren avslører fasiten. Du kan endre både mistenkt og begrunnelse fram til avsløringen."),
                false);
        }
        return 1;
    }

    /** True only after all three optional bells have been found and handed back to LFPSAS. */
    public static boolean isGardenQuestComplete(ServerPlayer player) {
        if (player == null) return false;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        for (String id : List.of("julebjelle_1", "julebjelle_2", "julebjelle_3")) {
            if (!data.hasEvidence(player, id) || !data.hasEvidenceDelivery(player, "lfpsas", id)) return false;
        }
        return true;
    }

    /** One-time seasonal reward for completing LFPSAS's optional garden quest. */
    public static void grantGardenReward(ServerPlayer player) {
        if (player == null) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!isGardenQuestComplete(player) || data.hasGardenRewardClaimed(player)) return;

        net.minecraft.world.item.ItemStack cookies =
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKIE, 8);
        cookies.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
            Component.literal("§6LFPSAS' hjemmelagde pepperkaker"));
        net.minecraft.world.item.ItemStack bell =
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BELL);
        bell.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
            Component.literal("§eLFPSAS' lille julebjelle"));

        if (!player.getInventory().add(cookies.copy())) player.drop(cookies, false);
        if (!player.getInventory().add(bell.copy())) player.drop(bell, false);
        data.markGardenRewardClaimed(player);
        player.displayClientMessage(Component.literal(
            "§a§lLFPSAS' JULEOVERRASKELSE! §fDu får åtte hjemmelagde pepperkaker og en liten julebjelle. "
                + "«Tusen takk for at du hjalp meg. Nå blir det ordentlig jul i hagen!»"), false);
    }

    /**
     * Gives a one-time keepsake to players who completed the investigation and submitted
     * a reasoned theory. It is awarded only after the finale is officially revealed.
     */
    public static void grantFinalReward(ServerPlayer player) {
        if (player == null) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String theory = data.theoryFor(player);
        String explanation = data.theoryExplanationFor(player);
        if (!data.isFinaleRevealed()
            || theory.isBlank()
            || explanation.isBlank()
            || !EasyNpcIntegration.isInvestigationComplete(player)
            || data.hasFinalRewardClaimed(player)) {
            return;
        }

        boolean correct = isCorrectTheory(theory, data);
        net.minecraft.world.item.ItemStack medal =
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET);
        medal.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
            Component.literal(correct ? "§6Mesteretterforskermerket – HMS" : "§eEtterforskermerket – HMS"));
        if (!player.getInventory().add(medal.copy())) {
            player.drop(medal, false);
        }
        data.markFinalRewardClaimed(player);
        player.displayClientMessage(Component.literal(
            correct
                ? "§aDu løste saken. Du har fått Mesteretterforskermerket som bevis på etterforskningen."
                : "§6Du fullførte etterforskningen. Du har fått Etterforskermerket som minne om saken."),
            false);
    }

    private static String canonicalSuspect(String suspect) {
        if (suspect.equalsIgnoreCase("Proxmiozz")) return "Proxmiozz";
        if (suspect.equalsIgnoreCase("NerdOmega")) return "NerdOmega";
        if (suspect.equalsIgnoreCase("LFPSAS")) return "LFPSAS";
        if (suspect.equalsIgnoreCase("Xapham")) return "Xapham";
        if (suspect.equalsIgnoreCase("RockThatClock") || suspect.equalsIgnoreCase("HMS")) return "RockThatClock";
        return null;
    }

    private static boolean isCorrectTheory(String theory, MysterySavedData data) {
        String solution = data.solutionName();
        return !solution.isBlank() && (
            theory.equalsIgnoreCase(solution)
                || (theory.equalsIgnoreCase("HMS") && solution.equalsIgnoreCase("RockThatClock"))
                || (theory.equalsIgnoreCase("RockThatClock") && solution.equalsIgnoreCase("HMS")));
    }


    /** Admin allow-list for doors that form part of the mystery route. */
    public static int adminMysteryDoor(CommandSourceStack source, boolean add) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("§cStå ved døren og bruk kommandoen som spiller."));
            return 0;
        }
        HitResult hit = player.pick(6.0D, 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) {
            source.sendFailure(Component.literal("§cSe direkte på en dør innen seks blokker."));
            return 0;
        }
        BlockPos pos = blockHit.getBlockPos();
        var state = player.serverLevel().getBlockState(pos);
        if (!(state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES))) {
            source.sendFailure(Component.literal("§cBlokken du ser på er ikke en dør, falluke eller port."));
            return 0;
        }

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String dimension = player.serverLevel().dimension().location().toString();
        boolean changed = false;
        for (BlockPos candidate : List.of(pos, pos.above(), pos.below())) {
            if (add) changed |= data.addMysteryDoor(dimension, candidate);
            else changed |= data.removeMysteryDoor(dimension, candidate);
        }

        final boolean doorChanged = changed;
        if (add) {
            source.sendSuccess(() -> Component.literal(doorChanged
                ? "§aDøren er registrert som en del av julemysteriet. Den kan nå åpnes av spillere med /jul aktiv."
                : "§7Denne døren er allerede registrert."), false);
        } else {
            source.sendSuccess(() -> Component.literal(doorChanged
                ? "§aDøren er fjernet fra mysteriets adgangsliste."
                : "§7Døren var ikke registrert."), false);
        }
        return 1;
    }

    public static int adminMysteryDoorList(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        source.sendSuccess(() -> Component.literal(
            "§6Registrerte mysteriedører: §f" + data.mysteryDoorCount()
                + "\n§7Bruk /jul admin door add eller /jul admin door remove mens du ser på en dør."), false);
        return 1;
    }

    /** Seeds the fixed culprit and default reveal text without exposing either to players. */
    private static void ensureCanonicalFinale(MysterySavedData data) {
        if (data == null || data.isFinaleRevealed()) return;
        String storedText = data.finaleText();
        boolean isLegacyDefault = storedText.equals(LEGACY_DEFAULT_FINALE_TEXT);
        String explanation = storedText.isBlank() || isLegacyDefault
            ? DEFAULT_FINALE_TEXT : storedText;
        if (!CANONICAL_SOLUTION.equals(data.solutionName()) || !explanation.equals(storedText)) {
            data.configureFinale(CANONICAL_SOLUTION, explanation);
        }
    }

    /** Administrator-only status; this never reveals the culprit or the stored explanation. */
    public static int adminFinaleStatus(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        ensureCanonicalFinale(data);
        if (data.isFinaleRevealed()) {
            source.sendSuccess(() -> Component.literal("§aFasiten er allerede avslørt."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal(
            "§6§lFASITSTATUS\n§aLøsningen er konfigurert og lagret privat.\n"
                + "§eAvsløringen er tilgjengelig når som helst.\n"
                + "§7Bruk §f/jul admin fasit reveal §7for å publisere forklaringen når etterforskningen er ferdig."), false);
        return 1;
    }

    public static int configureFinale(CommandSourceStack source, String suspect, String explanation) {
        String canonical = canonicalSuspect(suspect);
        if (canonical == null || !CANONICAL_SOLUTION.equals(canonical)
            || explanation == null || explanation.isBlank()) {
            source.sendFailure(Component.literal("§cMorderen er fastlagt i historien. Bruk RockThatClock (eller HMS som eldre alias) og oppgi en forklaring."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        if (data.isFinaleRevealed()) {
            source.sendFailure(Component.literal("§cFasiten er allerede avslørt og kan ikke endres."));
            return 0;
        }
        data.configureFinale(canonical, explanation.trim());
        source.sendSuccess(() -> Component.literal(
            "§aFasiten er lagret i serverens verdensdata. Den er ikke sendt til spillerne. "
                + "Den kan avsløres når som helst med /jul admin fasit reveal."),
            false);
        return 1;
    }

    public static int adminRevealStatus(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        ensureCanonicalFinale(data);
        if (data.isFinaleRevealed()) {
            source.sendFailure(Component.literal("§eFasiten er allerede avslørt."));
            return 0;
        }
        if (!data.isFinaleReady()) {
            source.sendFailure(Component.literal(
                "§cFasiten er ikke konfigurert. Bruk §f/jul admin fasit set <morder> <forklaring> §cfør avsløringen."));
            return 0;
        }

        data.revealFinale();
        source.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
            "§6§l✦ JULEMYSTERIET – DEN ENDELIGE FASITEN ✦\n"
                + "§fEtterforskningen er over. Her er forklaringen:\n"
                + "§c§lMorderen: " + data.solutionName() + "\n"
                + "§f" + data.finaleText()
                + "\n§aSaken er avsluttet. God jul!"),
            false);

        for (ServerPlayer online : source.getServer().getPlayerList().getPlayers()) {
            String theory = data.theoryFor(online);
            if (!theory.isBlank()) {
                online.displayClientMessage(Component.literal(
                    "§6Din teori var §f" + theory + "§6: "
                        + (isCorrectTheory(theory, data) ? "§aDu hadde rett!" : "§cIkke helt riktig.")
                        + " §7Fasiten var §f" + data.solutionName() + "§7."
                        + "\n§7Din begrunnelse: §f" + data.theoryExplanationFor(online)),
                    false);
            }
            grantFinalReward(online);
        }
        source.sendSuccess(() -> Component.literal("§aFasiten er avslørt for alle spillere."), false);
        return 1;
    }

}
