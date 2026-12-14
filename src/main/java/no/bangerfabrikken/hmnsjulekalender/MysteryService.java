package no.bangerfabrikken.hmnsjulekalender;

import java.time.LocalDate;
import java.time.ZoneId;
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
    private static final ZoneId NORWAY = ZoneId.of("Europe/Oslo");
    private static final LocalDate REVEAL_DATE = LocalDate.of(2026, 12, 24);
    private static final String CANONICAL_SOLUTION = "RockThatClock";
    private static final String DEFAULT_FINALE_TEXT = "Morderen var RockThatClock. Det var han som var HMS. Han iscenesatte HMS-identitetens død ved å fjerne den gamle avataren gjennom en administrativ overføring og la en HMS-liknende figur bli stående som avledningsspor. Han kunne deretter opptre som RockThatClock, mens den gamle operatørnøkkelen og rettighetene fortsatt var aktive. Kassen NORDLYS-17 fraktet den gamle HMS-navneplaten og operatørnøkkelen ut av HMS HQ. Casinoet delte betalingen for å holde forflytningen utenfor den vanlige protokollen. Xapham ble brukt til å flytte lasten. Redstone-kretsen stanset veggklokken ved midnatt mens serverloggen fortsatte, og skapte dermed et falskt tidsbilde. Den gamle operatørprotokollen viser at HMS og R.K. brukte samme nøkkel. RockThatClock var ikke bare teknikeren som fant sporene – han var HMS hele tiden, og han sto bak den iscenesatte døden og forsøket på å skjule identiteten sin.";

    private record EvidenceLink(
        String id, String first, String second, String title, String question,
        String optionA, String optionB, String optionC, String correct, String finding, String wrongHint
    ) {}

    private static final List<EvidenceLink> REQUIRED_LINKS = List.of(
        new EvidenceLink("access", "vaktliste", "hms_logg", "Hvem var egentlig på fjerde etasje?",
            "Vaktlisten sier at etasjen skulle være tom, men loggen registrerer aktivitet. Hva kan du konkludere med?",
            "Vaktlisten beviser at ingen kom inn.",
            "Minst én registrering gir et ufullstendig bilde. Loggen viser aktivitet, men ikke hvem som var der.",
            "Vedlikeholdsloggen må være falsk fordi vaktlisten sier noe annet.", "b",
            "Du kan ikke bruke vaktlisten til å utelukke noen. Loggen viser aktivitet i etasjen, men identifiserer ikke personen.",
            "Se forskjellen mellom planlagt adgang og registrert aktivitet. Ingen av dokumentene navngir personen."),
        new EvidenceLink("time", "hms_logg", "vitne_notat", "Hva vet vi om tidspunktet?",
            "Loggen og vitnet beskriver aktivitet i fjerde etasje, men tidene stemmer ikke. Hva er den tryggeste tolkningen?",
            "Systemstempelet viser nøyaktig når handlingen skjedde.",
            "Vitnet kan identifisere personen ved trappen.",
            "Vitnet bekrefter lys og en skikkelse, men klokkeslettet er usikkert fordi tidskildene kan ha vist ulik tid.", "c",
            "Riktig. Strømblinket kan ha påvirket gangklokken, mens systemet registrerte sin egen tid. Du har et tidsrom – ikke et sikkert minutt eller et navn.",
            "Vitnet så lys og en skikkelse, men kunne ikke se ansiktet. Sammenlign hva klokkene faktisk målte."),
        new EvidenceLink("entry", "inventar", "skisse", "Hvordan kunne noen komme inn?",
            "Inventarlisten har en brikke uten signert retur. Skissen viser en servicegang. Hva forteller kombinasjonen?",
            "En brikke kan ha vært ute av kontroll, og servicegangen gir en mulig rute utenom hovedinngangen – men dokumentene navngir ikke den som brukte den.",
            "Den som hadde ansvar for inventaret, brukte brikken.",
            "Den røde markeringen beviser at servicegangen var åpen den kvelden.", "a",
            "Du har funnet en mulig adgangsvei som ikke nødvendigvis vises i den vanlige oversikten. Det er en mulighet, ikke en identifikasjon.",
            "Inventarlisten sier ikke hvem som hadde brikken. Skissen viser en rute, ikke hvem som gikk den."),
        new EvidenceLink("parcel", "skisse", "leveranse", "Hvor ble pakken flyttet?",
            "Xapham flyttet en forseglet pakke, og skissen viser en rød rute fra varemottaket. Hva kan dette bevise?",
            "Pakken inneholdt noe ulovlig.",
            "Kvitteringen beviser hvem som bestilte pakken.",
            "Pakken kan ha blitt flyttet via servicegangen, men innhold og mottaker er fortsatt ukjent.", "c",
            "Dette gir en konkret mulig bevegelse gjennom bygget. Du må fortsatt finne ut hvem som ba om flyttingen, og hva pakken hadde med saken å gjøre.",
            "Kvitteringen sier ikke hva pakken inneholdt. Xapham bekrefter flyttingen, ikke bestilleren eller mottakeren."),
        new EvidenceLink("cargo_route", "leveranse", "sjopiratskip_manifest", "Gikk pakken fra HMS HQ til sjørøverskipet?",
            "Kvitteringen viser 17,4 kilo og en mørkeblå tauende. Manifestet viser samme vekt og emballasjespor, men en annen referanse. Hva er den mest forsvarlige konklusjonen?",
            "Manifestet beviser hvem som fraktet pakken og hva den inneholdt.",
            "Det er to forskjellige pakker fordi referansen mangler på kvitteringen.",
            "Vekt og emballasjespor støtter at dokumentene gjelder samme forsendelse, som ble ført videre til sentrum. Mottaker og innhold er fortsatt ukjent.", "c",
            "Riktig. To uavhengige kjennetegn peker mot samme kasse. Det viser en sannsynlig rute – ikke hvem som bar den eller hva den inneholdt.",
            "Se etter hva som faktisk kan sammenlignes: vekten og tauet. Et manglende referansefelt beviser ikke at det er en annen pakke."),
        new EvidenceLink("hidden_payment", "sjopiratskip_manifest", "casino_regnskap", "Hva ble skjult med NORDLYS-17?",
            "Manifestet ber om at lasten ikke føres i vanlig varemottak. Casinoets bok viser to betalinger med samme referanse og en merknad om å holde lasten ute av protokollen. Hva viser dette?",
            "R.K. er med sikkerhet personen som drepte HMS.",
            "Det finnes et pengespor knyttet til å skjule lasten, men «R.K.» er ikke nok til å identifisere mottakeren.",
            "Casinoet eide pakken og beviste at den inneholdt ulovlige gjenstander.", "b",
            "Riktig. Du har dokumentert en skjult betaling knyttet til lasten. Men forkortelsen kan være en kontokode eller initialer – den er ikke en identifikasjon eller en drapstilståelse.",
            "Ikke hopp fra en forkortelse til en person. Hva er det regnskapssiden faktisk dokumenterer?"),
        new EvidenceLink("audit_motive", "hms_logg", "casino_regnskap", "Hvorfor undersøkte HMS NORDLYS-17?",
            "Vedlikeholdsloggen har HMS sitt notat om å avstemme NORDLYS-17 før jul. Casinoets regnskap viser en skjult betaling med samme referanse. Hva kan vi konkludere?",
            "HMS hadde identifisert R.K. og ble drept for å hindre en avsløring.",
            "Casinoets betaling er bevist å være helt uten forbindelse til HMS.",
            "HMS kan ha begynt å undersøke den skjulte lasten eller betalingen. Det gir en mulig grunn til at noen ville stoppe ham, men identifiserer verken mottakeren eller morderen.", "c",
            "Riktig. Nå har du en mulig motivlinje: HMS hadde notert samme referanse som dukker opp i en skjult betaling. Det er et mulig motiv – ikke bevis for hvem som handlet eller hvorfor.",
            "Hold deg til det dokumentene viser. Den samme referansen tyder på at HMS undersøkte lasten, men sier ikke hvem som sto bak eller hvem som drepte ham."),
        new EvidenceLink("clock_calibration", "hms_logg", "clockwork_note", "Kan noen ha styrt hva klokken viste?",
            "Vedlikeholdsloggen viser aktivitet og et klokkesymbol med tre korte streker. Kalibreringslappen viser en krets som kan stanse veggklokken mens serverloggen fortsetter. Hva kan vi si?",
            "Det beviser at RockThatClock manipulerte klokken.",
            "Loggen og lappen bruker samme kalibreringsmerke. Noen hadde en metode for å skape ulike tidsvisninger, men vi vet ikke hvem som brukte den.",
            "Veggklokken må ha vært ødelagt av strømbruddet.", "b",
            "Riktig. Du har en konkret metode og et gjentatt merke. Det viser at klokkejusteringen kan være del av saken, men identifiserer ikke personen ved kretsen.",
            "Se etter det samme tre-strek-merket. Det knytter dokumentene sammen, men ikke til et navn."),
        new EvidenceLink("clock_signature", "casino_regnskap", "clockwork_note", "Hvem står bak R.K.-merket?",
            "Casinoets regnskap bruker R.K. ved NORDLYS-17. Kalibreringslappen har samme merke og tre korte streker. Hva er den tryggeste konklusjonen?",
            "R.K. er definitivt morderen.",
            "Betalingen og klokkejusteringen kan knyttes til samme merking eller operatør, men det identifiserer ikke personen.",
            "Casinoet eide klokkesystemet.", "b",
            "Riktig. Du har en forbindelse mellom pengesporet og klokkejusteringen. Men R.K. er fortsatt en kode – ikke et bevist navn.",
            "Se etter den samme merkingen i begge dokumentene. En lik kode viser en forbindelse, ikke automatisk hvem som brukte den."),
        new EvidenceLink("operator_identity", "hms_logg", "operator_ledger", "Hva skjedde med HMS-identiteten?",
            "Vedlikeholdsloggen ender med en administrativ overføring. Operatørprotokollen viser samme nøkkel ved «HMS» og «R.K.», og et nyere visningsnavn er delvis bevart som «Rock…Clock». Hva er den best støttede konklusjonen?",
            "Det beviser at RockThatClock drepte HMS.",
            "HMS-profilen kan ha blitt avviklet mens samme operatørnøkkel fortsatte under et nyere visningsnavn som kan være RockThatClock. Det peker mot en mulig iscenesatt identitetsendring, men beviser ikke hvem som utførte den.",
            "HMS døde garantert på vanlig måte, og nøkkelen ble slettet.", "b",
            "Riktig. Den gamle HMS-identiteten ser ut til å ha blitt overført til en ny profil. Det er et sterkt spor mot RockThatClock, men det identifiserer ikke alene hvem som utførte handlingene den kvelden.",
            "Se både på avslutningen i serverloggen og den avrevne navnelinjen i protokollen. De kan peke mot et nytt visningsnavn, men de beviser ikke i seg selv et drap."),
        new EvidenceLink("identity_alias", "clockwork_note", "operator_ledger", "Hvilket visningsnavn kan ha overtatt R.K.-nøkkelen?",
            "Kalibreringslappen bruker R.K.-merket. Operatørprotokollen har samme merke ved en nøkkel som tidligere sto under HMS, og den avrevne navnelinjen viser «Rock…Clock». Hvilken forklaring passer best?",
            "Navnelinjen beviser at RockThatClock drepte HMS.",
            "R.K.-merket og navnefragmentet kan peke mot RockThatClock som nytt visningsnavn for HMS-nøkkelen, men en delt nøkkel eller en overføring til en annen bruker er fortsatt mulig.",
            "R.K. viser bare til casinoets regnskapsfører og kan ikke ha noe med tekniske nøkler å gjøre.", "b",
            "Riktig. Du har et konkret identitetsspor mot RockThatClock, men ikke en tilståelse eller et selvstendig bevis på hvem som utførte den iscenesatte døden.",
            "Koble den samme R.K.-merkingen med det delvise navnefragmentet. Det antyder en ny profil, men sier ikke hvem som brukte den."),
        new EvidenceLink("clock_warning", "hms_logg", "melding", "Hvorfor kom advarselen om klokkeslettet?",
            "Meldingen ber oss kontrollere det første klokkeslettet. Hva betyr den sammen med vedlikeholdsloggen?",
            "Meldingen viser at noen visste at tidsopplysningene kunne villede, men avsenderen er ukjent.",
            "Avsenderen har innrømmet å ha manipulert loggen.",
            "Meldingen beviser nøyaktig når HMS døde.", "a",
            "Advarselen er et spor om mulig feil i tidslinjen – ikke en tilståelse. Avsenderen og motivet er fortsatt ukjent.",
            "Meldingen mangler avsender og gir ikke et nytt klokkeslett. Den ber deg kontrollere om tidskilden er pålitelig."),
        new EvidenceLink("cell_access", "cell_report", "inventar", "Hvorfor ble brikken aldri levert tilbake?",
            "Avhørsnotatet sier at brikken aldri ble fysisk levert, mens inventarlisten viser retur uten signatur. Hva viser dette?",
            "Det finnes et hull i kontrollkjeden, men ingen av kildene identifiserer brukeren.",
            "Proxmiozz tok brikken.",
            "Alt var i orden.", "a",
            "Riktig. En administrativ avslutning er ikke det samme som fysisk retur.",
            "Se forskjellen mellom lukket sak og signert retur."),
        new EvidenceLink("lab_corroboration", "lab_samples", "hms_logg", "Hva bekrefter laboratoriet?",
            "Hva kan sammenligningen av tråd, symbol og tid støtte?",
            "Flere detaljer peker mot samme transport- og klokkespor, men sier ikke hvem som håndterte dem.",
            "NerdOmega beviser at RockThatClock var der.",
            "Alle tidsstempler er falske.", "a",
            "Riktig. Flere spor støtter hverandre, men analysen identifiserer ingen person.",
            "En sammenligning styrker en forbindelse, ikke en identifikasjon."),
        new EvidenceLink("reactor_timing", "reactor_report", "clockwork_note", "Hva forklarer strømrapporten?",
            "Hva kan strømfallet og kalibreringslappen sammen fortelle?",
            "Strømfallet kan ha påvirket veggklokken, men kretsen viser også en mulig manuell metode.",
            "Reaktoren ble sabotert.",
            "Heisloggen identifiserer brukeren.", "a",
            "Riktig. Rapporten gir teknisk kontekst, ikke et navn.",
            "Skill strømavvik, heisbruk og klokkemekanisme."),
        new EvidenceLink("operator_code", "museum_catalog", "casino_regnskap", "Hva betyr R.K. i regnskapet?",
            "Museet sier at R.K. var en kode brukt av flere. Hva er tryggest?",
            "R.K. kan være en teknisk kode, ikke et entydig personnavn.",
            "Initialene beviser mottakeren.",
            "Museet eide casinoet.", "a",
            "Riktig. Koden alene identifiserer ingen.",
            "En kode brukt av flere peker ikke ut én person."),
        new EvidenceLink("planned_cargo", "brewery_ledger", "sjopiratskip_manifest", "Var transporten planlagt på forhånd?",
            "Fraktboken viser betaling før flyttingen og samme vekt som manifestet. Hva støtter dette?",
            "Transporten kan ha vært planlagt før Xapham fikk beskjed, men betaleren er ukjent.",
            "Proxmiozz bestilte drapet.",
            "Vekten beviser innholdet.", "a",
            "Riktig. Dato og vekt støtter planlagt transport, ikke identiteten til bestilleren.",
            "Ikke gjør tidsmessig sammenheng om til identifikasjon."),
        new EvidenceLink("warning_context", "pub_note", "analyse", "Hva visste NerdOmega før hendelsen?",
            "Notatet viser en advarsel til HMS. Hva kan det fortelle?",
            "NerdOmega kjente til risikoen og forsøkte å advare HMS, men mottak er ikke bekreftet.",
            "NerdOmega tilstår å ha vært på åstedet.",
            "HMS ignorerte alle advarsler.", "a",
            "Riktig. Notatet gir bakgrunn, ikke en tilståelse.",
            "Det mangler bekreftelse på at meldingen ble lest."),
        new EvidenceLink("symbol_history", "xmas_symbol", "clockwork_note", "Hvor gammelt er tre-strek-symbolet?",
            "Kortet er merket før overføringen. Hva støtter det?",
            "Merket var i bruk før hendelsen og knytter den gamle modulen til kalibreringssporet.",
            "Kortet beviser hvem som laget kretsen.",
            "XMAS var åstedet.", "a",
            "Riktig. Kortet daterer symbolet, ikke brukeren.",
            "Kortet sier når merket fantes, ikke hvem som brukte det."),
        new EvidenceLink("classic_key", "classic_token", "operator_ledger", "Hva knytter Classic-kortet til protokollen?",
            "Kortet og protokollen har samme serienummer. Hva er konklusjonen?",
            "En eldre profil brukte samme tekniske nøkkel, men serienummeret sier ikke hvem som bar kortet.",
            "Alle Classic-spillere hadde adgang til HMS HQ.",
            "NerdOmega flyttet pakken.", "a",
            "Riktig. Serienummeret binder systemene sammen, ikke en bestemt person.",
            "Et serienummer følger utstyret, ikke nødvendigvis personen.")
    );

    private MysteryService() {}

    public static int open(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        ensureCanonicalFinale(MysterySavedData.get(player.serverLevel()));
        ensureInvestigationShovel(player);
        boolean newlyOpened = JulModeService.enter(player);
        if (newlyOpened) {
            VirtualEvidenceService.sync(player, true);
            source.sendSuccess(() -> Component.literal(
                "§c§l✦ JULEMYSTERIET: HVEM DREPTE HMS? ✦\n"
                    + "§fKvelden før juleavslutningen ble HMS funnet død i fjerde etasje på HMS HQ. Etasjen skulle være tom. Likevel viser vedlikeholdsloggen aktivitet, vaktlisten er endret, og en forseglet pakke ble flyttet gjennom bygget. Ingen vet sikkert når det skjedde – eller hvem som var der.\n"
                    + "§7Oppgaven din er å rekonstruere kvelden: hvem kunne komme inn, hvordan ble en uregistrert pakke flyttet, hvem betalte for å skjule den, og hvorfor stemmer ikke klokkeslettene? Følg sporene fra politistasjonen via HMS HQ, sjørøverskipet og casinoet til de siste kontrollstedene. Hvert funn peker videre til en bestemt person eller et bestemt dokument. Start hos Proxmiozz på politistasjonen. Fasiten er låst til julaften."
                    + "\n\n§6§lSEKS KAPITLER – ÉN SAMMENHENGENDE ETTERFORSKNING"
                    + "\n§7Alle seks kapitler kan gjennomføres samme dag. Finn 20 hovedbevis, legg fram de 21 nødvendige dokumentleveringene og løs 20 deduksjoner. De åtte siste stedene er en integrert del av hovedhistorien, ikke valgfrie sideoppdrag."
                    + "\n§7Du får alltid ett konkret neste steg etter funn og leveringer. Bruk §f/jul luke §7for neste oppgave, §f/jul koordinater §7for nøyaktig søkepunkt og §f/jul bevis §7for mappen."
                    + "\n§7Det eneste som fortsatt er låst, er fasiten. Den åpnes først 24. desember 2026."),
                false);
        } else {
            source.sendSuccess(() -> Component.literal(
                "§7Etterforskningen er allerede aktiv. Skriv §f/jul bevis §7for å åpne mappen din."),
                false);
        }
        // Re-show the current task and any unanswered deduction prompts whenever
        // the player opens /jul again, including after reconnecting or missing chat.
        EasyNpcIntegration.notifyNextObjective(player);
        notifyAvailableDeductions(player);
        return 1;
    }

    /** Supplies a basic field shovel when the player has no shovel in their inventory. */
    private static void ensureInvestigationShovel(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            net.minecraft.world.item.ItemStack stack = player.getInventory().getItem(slot);
            if (isShovelItem(stack.getItem())) return;
        }
        net.minecraft.world.item.ItemStack shovel =
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SHOVEL);
        shovel.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
            Component.literal("§6Etterforskerens spade"));
        if (!player.getInventory().add(shovel.copy())) {
            player.drop(shovel, false);
        }
    }

    private static boolean isShovelItem(net.minecraft.world.item.Item item) {
        return item == net.minecraft.world.item.Items.WOODEN_SHOVEL
            || item == net.minecraft.world.item.Items.STONE_SHOVEL
            || item == net.minecraft.world.item.Items.IRON_SHOVEL
            || item == net.minecraft.world.item.Items.GOLDEN_SHOVEL
            || item == net.minecraft.world.item.Items.DIAMOND_SHOVEL
            || item == net.minecraft.world.item.Items.NETHERITE_SHOVEL;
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
        {"proximozz", "vaktliste"},
        {"nerdomega", "hms_logg"},
        {"nerdomega", "analyse"},
        {"lfpsas", "vitne_notat"},
        {"lfpsas", "inventar"},
        {"xapham", "skisse"},
        {"xapham", "leveranse"},
        {"proximozz", "sjopiratskip_manifest"},
        {"nerdomega", "casino_regnskap"},
        {"nerdomega", "clockwork_note"},
        {"hms", "operator_ledger"},
        {"hms", "melding"},
        {"hms", "hms_logg"},
        {"proximozz", "cell_report"}, {"nerdomega", "lab_samples"},
        {"xapham", "reactor_report"}, {"proximozz", "museum_catalog"},
        {"proximozz", "brewery_ledger"}, {"nerdomega", "pub_note"},
        {"nerdomega", "xmas_symbol"}, {"nerdomega", "classic_token"}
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
            .filter(id -> !id.startsWith("julebjelle_") && !id.startsWith("bonus_")).count();
        int interviews = data.interviewsFor(player).size();
        int total = EvidenceCatalog.storyEvidence().size();
        int deliveries = completedDeliveryCount(data, player);
        String finaleStatus = data.isFinaleRevealed() ? "§aAvslørt" : "§eLåst til 24. desember";
        source.sendSuccess(() -> Component.literal(
            "§c§lJULEMYSTERIET §8» §f" + (JulModeService.isActive(player) ? "Aktivt" : "Ikke aktivt")
                + "\n§7Kapittel: §f" + EasyNpcIntegration.chapterFor(player) + "§7/§f6"
                + "\n§7Bevis funnet: §f" + found + "§7/§f" + total
                + "\n§7Bevis lagt fram: §f" + deliveries + "§7/" + REQUIRED_DELIVERIES.length
                + "\n§7Sammenhenger oppdaget: §f" + completedLinkCount(data, player) + "§7/" + REQUIRED_LINKS.size()
                + "\n§7Samtaletemaer undersøkt: §f" + interviews
                + "\n§7Avhørsvalg tatt: §f" + EasyNpcIntegration.interrogationChoiceNotes(player).size() + "§7/§f6"
                + "\n§7Julebjeller funnet: §f" + gardenBellCount(data, player) + "§7/§f3"
                + "\n§7Neste steg: §f" + EasyNpcIntegration.objectiveFor(player)
                + "\n§7Fasiten: " + finaleStatus
                + "\n§7Skriv §f/jul sak §7for å se hva sporene samlet forteller."),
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
        message.append("\n\n§8Alle kapitler kan fullføres samme dag. Bruk /jul koordinater hvis du trenger nøyaktig søkepunkt. Den endelige fasiten åpnes 24. desember 2026 (norsk tid).");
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

        BlockPos pos = placement.anchor();
        String method = placement.isBuried()
            ? "Grav opp akkurat denne dekkblokken med en spade. En personlig cache vises i hullet."
            : "Se etter den registrerte bevisrammen på dette punktet og høyreklikk den.";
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
            "§7For §fsurface§7: stå innen 2,5 blokker fra en tom item frame og bruk §f/jul admin evidence place <id> surface§7. "
                + "Systemet velger nærmeste tomme frame og overskriver aldri en dekorativ gjenstand. "
                + "For §fburied§7: se direkte på den nøyaktige dekkblokken og bruk §f/jul admin evidence place <id> buried§7. "
                + "Spilleren må grave opp akkurat den blokken med spade. En personlig kiste vises i hullet; ingen permanent kiste plasseres."),
            false);
        return 1;
    }

    /** Audits the world setup and reports every missing main clue placement. */
    public static int adminSetupCheck(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        List<EvidenceCatalog.Evidence> mainEvidence = EvidenceCatalog.storyEvidence();
        int placed = 0;
        source.sendSuccess(() -> Component.literal("§6§lJULEMYSTERIET – OPPSETTSKONTROLL §8(" + mainEvidence.size() + " hovedbevis)"), false);
        for (EvidenceCatalog.Evidence evidence : mainEvidence) {
            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidence.id());
            if (placement == null) {
                source.sendSuccess(() -> Component.literal("§c[MANGLER] §f" + evidence.id() + " §8— §7" + evidence.title()
                    + " §8| §7/jul admin evidence place " + evidence.id() + " surface"), false);
            } else {
                placed++;
                BlockPos pos = placement.anchor();
                source.sendSuccess(() -> Component.literal("§a[OK] §f" + evidence.id() + " §8— §7"
                    + placement.mode() + " §8| §7" + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                    + " §8(" + placement.dimension() + ")"), false);
            }
        }
        final int placedCount = placed;
        source.sendSuccess(() -> Component.literal("§6Hovedbevis plassert: §f" + placedCount + "§7/§f" + mainEvidence.size()
            + (placedCount == mainEvidence.size() ? " §a– alle hovedbevis har en plassering." : " §c– plasser de manglende bevisene før spilltest.")), false);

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
        source.sendSuccess(() -> Component.literal("§6Registrerte dører/porter: §f" + data.mysteryDoorCount()
            + " §8| §7NPC-ruter åpner bare dører som er registrert med §f/jul admin door add§7."), false);
        source.sendSuccess(() -> Component.literal("§7Bruk §f/jul admin evidence list §7for alle funn og §f/jul admin guide §7for full oppsettsrekkefølge."), false);
        return placedCount == mainEvidence.size() && boundNpcCount == requiredNpcs.size() ? 1 : 0;
    }

    /** Prints the recommended administrator setup sequence and route IDs. */
    public static int adminSetupGuide(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§6§lENKEL OPPSKRIFT – HVEM DREPTE HMS?\n"
            + "§eOBLIGATORISK – 3 STEG\n"
            + "§e1. §fOpprett og bind samtale-NPC-ene: Proxmiozz, NerdOmega, LFPSAS, Xapham og RockThatClock. Stå ved én NPC om gangen og bruk §7/jul admin npc bind-nearest\n"
            + "§e2. §fPlasser de tjue hovedbevisene. Stå ved en tom item frame for §7surface§f, eller se på en egnet jord-/snøblokk for §7buried§f. Bruk §7/jul admin evidence place <id> surface§f.\n"
            + "§e3. §fKjør §7/jul admin setup§f. Alle tjue hovedbevis skal vise §a[OK]§f. Ferdig – spillerne kan starte med §7/jul§f.\n\n"
            + "§6VALGFRITT – MER LIV I VERDENEN\n"
            + "§7NPC-ruter er bare en visuell bonus. Hvis du vil at NPC-ene skal gå foran spillerne, bruk §f/jul admin npc path start <scene>§7, stå på hvert punkt og bruk §f/jul admin npc path add <scene>§7. Hopp over dette hvis du vil ha enklest mulig oppsett.\n"
            + "§7Registrer bare dører med §f/jul admin door add§7 hvis en valgfri NPC-rute faktisk må åpne dem. Proxmiozz sin tur til sjørøverskipet og casinoet kan også tas på egen hånd.\n"
            + "§7De tre julebjellene hos LFPSAS er valgfrie. De påvirker ikke hovedhistorien.\n\n"
            + "§6FASITEN\n"
            + "§7Løsningen er allerede konfigurert privat. §f/jul admin fasit§7 viser status. §f/jul admin fasit reveal§7 fungerer først 24. desember 2026 (Europe/Oslo), også for OP.\n"
            + "§8Scene-ID-er hvis du bruker valgfrie ruter: proxmiozz_office, nerdomega_bunker, lfpsas_garden, xapham_serverroom, rockthatclock_fourth_floor, proximozz_city\n"
            + "§8Viktig: surface binder nærmeste tomme item frame og overskriver aldri dekor. Buried er én eksakt dekkblokk som spilleren må grave opp med spade."), false);
        source.sendSuccess(() -> Component.literal("§6§lDE TJUE HOVEDBEVISENE"), false);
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

    public static int adminPlaceEvidence(CommandSourceStack source, String id, String requestedMode) {
        String mode = requestedMode == null ? "surface" : requestedMode.toLowerCase(java.util.Locale.ROOT);
        if (!mode.equals("surface") && !mode.equals("buried")) {
            source.sendFailure(Component.literal("§cUkjent plasseringstype. Bruk §fsurface §cellers §fburied§c."));
            return 0;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå ved blokken og se på den når du bruker kommandoen."));
            return 0;
        }
        if (EvidenceCatalog.get(id).isEmpty()) {
            source.sendFailure(Component.literal("Ukjent bevis-ID. Bruk §f/jul admin evidence list§c."));
            return 0;
        }
        if (mode.equals("surface")) {
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            ItemFrame frame = player.serverLevel().getEntitiesOfClass(
                ItemFrame.class, player.getBoundingBox().inflate(2.5D)).stream()
                .filter(candidate -> {
                    String boundId = data.evidenceForFrame(candidate.getUUID());
                    return id.equals(boundId) || (boundId == null && candidate.getItem().isEmpty());
                })
                .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(player)))
                .orElse(null);
            if (frame == null) {
                source.sendFailure(Component.literal(
                    "§cFant ingen tom eller allerede riktig bundet item frame innen 2,5 blokker. Stå helt inntil den tomme bevisframen og prøv igjen."));
                return 0;
            }

            String alreadyBound = data.evidenceForFrame(frame.getUUID());
            if (alreadyBound != null && !alreadyBound.equals(id)) {
                source.sendFailure(Component.literal(
                    "§cDenne item frame er allerede knyttet til beviset §f" + alreadyBound + "§c."));
                return 0;
            }
            if (!frame.getItem().isEmpty() && !id.equals(alreadyBound)) {
                source.sendFailure(Component.literal(
                    "§cDen nærmeste item frame inneholder allerede en gjenstand. Bruk en tom item frame og stå helt inntil den, så du ikke overskriver dekor."));
                return 0;
            }
            String dimension = player.serverLevel().dimension().location().toString();
            UUID previousFrameId = data.evidenceFrame(id);
            if (previousFrameId != null) clearEvidenceFrame(player, previousFrameId);

            ItemStack displayItem = evidenceDisplayItem(id);
            String title = EvidenceCatalog.get(id).map(EvidenceCatalog.Evidence::title).orElse(id);
            displayItem.set(DataComponents.CUSTOM_NAME, Component.literal("§6Funn: §f" + title));
            frame.setItem(displayItem, false);
            data.placeEvidence(id, dimension, frame.blockPosition(), "surface");
            data.setEvidenceFrame(id, frame.getUUID());
            VirtualEvidenceService.refreshAll(source.getServer().getPlayerList().getPlayers());
            source.sendSuccess(() -> Component.literal(
                "§aDokumentet §f" + title + " §aer nå festet i item frame. Spillere kan hente det når historien låser det opp. "
                    + "De får en ferdig skrevet bok i inventaret."), false);
            return 1;
        }

        HitResult hit = player.pick(8.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("Se direkte på en blokk innen 8 blokker."));
            return 0;
        }
        BlockPos anchor = blockHit.getBlockPos();
        BlockPos marker = anchor.above();
        if (!player.serverLevel().hasChunkAt(marker)
            || !player.serverLevel().getBlockState(marker).isAir()) {
            source.sendFailure(Component.literal(
                "§cDet må være en ledig luftblokk rett over den valgte blokken. Ingen verdensblokk ble endret."));
            return 0;
        }
        if (mode.equals("buried")
            && !ClaimAccessService.isSupportedBuriedCover(player.serverLevel().getBlockState(anchor))) {
            source.sendFailure(Component.literal(
                "§cUgyldig dekkblokk. Bruk gressblokk, jord, grov jord, rotfestet jord, podsol, mycel, sand, rød sand, grus eller snøblokk."));
            return 0;
        }

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String dimension = player.serverLevel().dimension().location().toString();
        if (data.hasOtherEvidenceAtMarker(id, dimension, marker)) {
            source.sendFailure(Component.literal(
                "§cEt annet bevis er allerede registrert på denne markørplassen. Velg en annen blokk."));
            return 0;
        }
        if (mode.equals("buried")
            && data.hasOverlappingBuriedSearchArea(id, dimension, anchor)) {
            source.sendFailure(Component.literal(
                "§cDenne cache-sonen overlapper en annen nedgravd cache. Flytt den minst sju blokker unna i X eller Z."));
            return 0;
        }

        if (mode.equals("buried")) {
            UUID previousFrameId = data.evidenceFrame(id);
            if (previousFrameId != null) clearEvidenceFrame(player, previousFrameId);
        }
        boolean changed = data.placeEvidence(id, dimension, anchor, mode);
        VirtualEvidenceService.refreshAll(source.getServer().getPlayerList().getPlayers());
        String placementDescription = mode.equals("buried")
            ? "Spilleren må grave opp akkurat denne dekkblokken med en spade. Da avdekkes en spiller-spesifikk kiste i hullet; blokken gjenopprettes når spilleren går unna eller avslutter mysteriet."
            : "Et fysisk papirark i en item frame viser dokumentets tittel; høyreklikk for å få en skrevet bok.";
        source.sendSuccess(() -> Component.literal(
            "§aBeviset §f" + id + " §able registrert som §f" + mode
                + " §aved §f" + anchor.getX() + " " + anchor.getY() + " " + anchor.getZ()
                + "§a. " + placementDescription
                + (changed ? "" : " §7(Plasseringen var allerede registrert.)")),
            false);
        return 1;
    }

    /** Uses recognisable vanilla Minecraft items as clue props in the evidence frame. */
    private static ItemStack evidenceDisplayItem(String evidenceId) {
        return new ItemStack(switch (evidenceId) {
            case "hms_logg", "melding" -> Items.CLOCK;
            case "inventar" -> Items.TRIPWIRE_HOOK;
            case "skisse", "sjopiratskip_manifest" -> Items.MAP;
            case "leveranse" -> Items.BARREL;
            case "casino_regnskap" -> Items.GOLD_NUGGET;
            case "clockwork_note" -> Items.COMPARATOR;
            case "operator_ledger" -> Items.NAME_TAG;
            case "vitne_notat" -> Items.FEATHER;
            case "analyse" -> Items.BOOK;
            default -> Items.PAPER;
        });
    }

    private static void clearEvidenceFrame(ServerPlayer player, UUID frameId) {
        if (player == null || frameId == null) return;
        for (ServerLevel level : player.getServer().getAllLevels()) {
            Entity entity = level.getEntity(frameId);
            if (entity instanceof ItemFrame frame) {
                frame.setItem(ItemStack.EMPTY, false);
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

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        StringBuilder report = new StringBuilder("§6§lSAKSMAPPEN – HVEM DREPTE HMS?\n");
        report.append("§7Dette er det materialet faktisk støtter. Skill mellom observasjoner og antakelser.\n");
        report.append("§7Bevis funnet: §f").append(data.evidenceFor(player).stream()
                .filter(id -> !id.startsWith("julebjelle_") && !id.startsWith("bonus_")).count())
            .append("§7/§f").append(EvidenceCatalog.storyEvidence().size())
            .append(" §8| §7Bevis lagt fram: §f").append(completedDeliveryCount(data, player))
            .append("§7/§f").append(REQUIRED_DELIVERIES.length)
            .append(" §8| §7Sammenhenger: §f").append(completedLinkCount(data, player))
            .append("§7/§f").append(REQUIRED_LINKS.size()).append("\n\n");

        report.append("§e§lETTERFORSKNINGSBRETT\n");
        for (EvidenceLink link : REQUIRED_LINKS) {
            if (data.hasEvidenceConnection(player, link.first(), link.second())) {
                report.append("§a✓ §f").append(link.title()).append("\n");
            } else if (data.hasEvidence(player, link.first()) && data.hasEvidence(player, link.second())) {
                report.append("§6• §f").append(link.title()).append(" §8– §7klar til å vurderes\n");
            }
        }
        report.append("\n");

        List<String> interrogationNotes = EasyNpcIntegration.interrogationChoiceNotes(player);
        report.append("§e§lAVHØRSVALG OG TILLEGGSMOMENTER\n");
        if (interrogationNotes.isEmpty()) {
            report.append("§8Ingen valgfrie avhør er gjennomført ennå. Når du har lagt fram et relevant bevis for en NPC, kan du følge opp saken på to ulike måter.\n");
        } else {
            for (String note : interrogationNotes) {
                report.append("§b• §f").append(note).append("\n");
            }
            report.append("§7Disse forklaringene gir kontekst, men er ikke selvstendige bevis.\n");
        }
        report.append("\n");

        boolean accessFound = data.hasEvidence(player, "vaktliste")
            || data.hasEvidence(player, "inventar");
        report.append("§e§l1. TILGANG OG ADGANGSBRIKKER\n");
        if (accessFound) {
            if (data.hasEvidence(player, "vaktliste")) {
                report.append("§f• Vaktlisten er endret etter utskrift, uten initialer.\n");
            }
            if (data.hasEvidence(player, "inventar")) {
                report.append("§f• Inventarlisten har en brikke uten signert retur og et duplisert brikkenummer.\n");
            }
            report.append("§7Foreløpig betydning: Registreringene kan ikke alene bekrefte hvem som hadde tilgang.\n");
        } else {
            report.append("§8Ikke undersøkt ennå.\n");
        }

        boolean timeFound = data.hasEvidence(player, "hms_logg")
            || data.hasEvidence(player, "analyse")
            || data.hasEvidence(player, "vitne_notat")
            || data.hasEvidence(player, "melding");
        report.append("\n§e§l2. TIDSLINJE OG OBSERVASJONER\n");
        if (timeFound) {
            if (data.hasEvidence(player, "hms_logg")) {
                report.append("§f• Vedlikeholdsloggen registrerer aktivitet etter planlagt stengetid.\n");
            }
            if (data.hasEvidence(player, "analyse")) {
                report.append("§f• NerdOmega har to tidslinjer som begge mangler uavhengig bekreftelse.\n");
            }
            if (data.hasEvidence(player, "vitne_notat")) {
                report.append("§f• Et vitne så lys og en skikkelse, men kunne ikke identifisere personen eller klokkeslettet sikkert.\n");
            }
            if (data.hasEvidence(player, "melding")) {
                report.append("§f• En anonym melding advarer mot å stole på det første klokkeslettet.\n");
            }
            report.append("§7Foreløpig betydning: Systemtid, veggklokke og menneskelig observasjon må ikke blandes sammen.\n");
        } else {
            report.append("§8Ikke undersøkt ennå.\n");
        }

        boolean movementFound = data.hasEvidence(player, "skisse")
            || data.hasEvidence(player, "leveranse");
        report.append("\n§e§l3. RUTE OG FORFLYTNING\n");
        if (movementFound) {
            if (data.hasEvidence(player, "skisse")) {
                report.append("§f• En senere rød markering viser en mulig rute fra varemottaket via servicegangen.\n");
            }
            if (data.hasEvidence(player, "leveranse")) {
                report.append("§f• En forseglet pakke ble registrert ved varemottaket, men mottakeren er ukjent.\n");
            }
            report.append("§7Foreløpig betydning: En pakke kan ha blitt flyttet inn via servicegangen, men dokumentene viser ikke hvem som tok imot den.\n");
        } else {
            report.append("§8Ikke undersøkt ennå.\n");
        }

        boolean cityTrailFound = data.hasEvidence(player, "sjopiratskip_manifest")
            || data.hasEvidence(player, "casino_regnskap");
        report.append("\n§e§l4. SENTRUM, LAST OG PENGESPOR\n");
        if (cityTrailFound) {
            if (data.hasEvidence(player, "sjopiratskip_manifest")) {
                report.append("§f• Manifestet viser en 17,4 kilos kasse med referansen NORDLYS-17 og et avskåret mottakerfelt.\n");
            }
            if (data.hasEvidence(player, "casino_regnskap")) {
                report.append("§f• Casinoets regnskap viser to delbetalinger med samme referanse og merknaden om å holde lasten ute av protokollen.\n");
            }
            report.append("§7Foreløpig betydning: En skjult betaling kan knyttes til transporten. HMS hadde notert samme referanse, så han kan ha begynt å undersøke pengesporet. Det er en mulig motivlinje – ikke bevis for hvem som drepte ham. «R.K.» er fortsatt uidentifisert.\n");
        } else {
            report.append("§8Ikke undersøkt ennå.\n");
        }

        boolean identityTrailFound = data.hasEvidence(player, "clockwork_note")
            || data.hasEvidence(player, "operator_ledger");
        report.append("\n§e§l5. KLOKKEVERK OG OPERATØRIDENTITET\n");
        if (identityTrailFound) {
            if (data.hasEvidence(player, "clockwork_note")) {
                report.append("§f• Kalibreringslappen viser en redstone-krets som kan stanse veggklokken mens serverloggen fortsetter.\n");
            }
            if (data.hasEvidence(player, "operator_ledger")) {
                report.append("§f• Operatørprotokollen viser samme nøkkel ved HMS og R.K., og at HMS-avatarens profil ble fjernet via administrativ overføring.\n");
            }
            report.append("§7Foreløpig betydning: Tidsmanipulering og en mulig identitetsoverføring kan knyttes til samme tekniske spor. Det kan være en iscenesatt avvikling av HMS-identiteten, men et ufullstendig logguttrekk beviser ikke hvem som utførte den.\n");
        } else {
            report.append("§8Ikke undersøkt ennå.\n");
        }

        boolean followUpFound = data.hasEvidence(player, "cell_report")
            || data.hasEvidence(player, "lab_samples")
            || data.hasEvidence(player, "reactor_report")
            || data.hasEvidence(player, "museum_catalog")
            || data.hasEvidence(player, "brewery_ledger")
            || data.hasEvidence(player, "pub_note")
            || data.hasEvidence(player, "xmas_symbol")
            || data.hasEvidence(player, "classic_token");
        report.append("\n§e§l6. DEN SISTE KONTROLLKJEDEN\n");
        if (followUpFound) {
            if (data.hasEvidence(player, "cell_report"))
                report.append("§f• Avhørsnotatet viser at adgangsbrikken ble meldt savnet, men aldri fysisk levert tilbake.\n");
            if (data.hasEvidence(player, "lab_samples"))
                report.append("§f• Laboratoriet fant sammenfall mellom tråd, symbol og tidskilder, men ingen personidentifikasjon.\n");
            if (data.hasEvidence(player, "reactor_report"))
                report.append("§f• Strøm- og heisrapporten viser et kort avvik og en tur uten registrert bruker.\n");
            if (data.hasEvidence(player, "museum_catalog"))
                report.append("§f• Militærmuseet viser at R.K. var en eldre operatørkode brukt av flere.\n");
            if (data.hasEvidence(player, "brewery_ledger"))
                report.append("§f• Fraktboken viser at transporten kan ha vært planlagt før den offisielle flyttingen.\n");
            if (data.hasEvidence(player, "pub_note"))
                report.append("§f• NerdOmega skrev en advarsel til HMS, men det er ikke bekreftet at den ble lest.\n");
            if (data.hasEvidence(player, "xmas_symbol"))
                report.append("§f• XMAS-kortet viser at tre-strek-symbolet var i bruk før overføringen.\n");
            if (data.hasEvidence(player, "classic_token"))
                report.append("§f• CLASSIC-kortet deler serienummer med den gamle operatørnøkkelen, men sier ikke hvem som bar det.\n");
            report.append("§7Foreløpig betydning: De siste stedene tester de samme sporene uavhengig. De styrker eller avgrenser hypoteser, men ingen av dem er en tilståelse.\n");
        } else {
            report.append("§8Ikke undersøkt ennå. Når den opprinnelige saken er ferdig, åpnes disse åtte kontrollstedene i rekkefølge.\n");
        }

        report.append("\n§6§lHVA MANGLER FØR EN KONKLUSJON?\n");
        if (EasyNpcIntegration.isInvestigationComplete(player)) {
            report.append("§aAlle tjue hovedbevis er funnet, alle tjueen leveringer er gjort og alle tjue sammenhenger er vurdert.\n");
            report.append("§fDu har nå flere sporlinjer å veie mot hverandre: adgang, tid, transport, betaling, operatøridentitet, strømavvik, advarsler og eldre arkivspor.\n");
            report.append("§fLever anklagen med §e/jul teori <navn> <begrunnelse>§f. Forklar hvordan sporene støtter konklusjonen. Du får ikke vite om du har rett før fasiten åpnes.");
        } else {
            report.append("§7Du må fullføre de gjenstående funnene og legge dokumentene fram for riktige personer.\n");
            report.append("§aNeste steg: §f").append(EasyNpcIntegration.objectiveFor(player));
        }

        source.sendSuccess(() -> Component.literal(report.toString()), false);
        notifyAvailableDeductions(player);
        return 1;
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
                    + "\n\n§7Teorien er lagret. Ingen får vite om den er riktig før fasiten åpnes på julaften."),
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
                "§cKapittel 6 – den siste kontrollkjeden – er ikke åpnet ennå. Fullfør den opprinnelige saken, inkludert leveringen av vedlikeholdsloggen og meldingen til RockThatClock."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!EasyNpcIntegration.isInvestigationComplete(player)) {
            source.sendFailure(Component.literal(
                "§cDu er ikke ferdig med etterforskningen. Alle tjue hovedbevis må finnes, alle tjueen nødvendige leveringer må gjøres, og alle tjue sammenhenger må vurderes før du kan levere en endelig teori."));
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
                    + "\n§7Du får ikke vite om teorien er riktig før fasiten åpnes på julaften. Du kan endre både mistenkt og begrunnelse fram til da."),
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
        String explanation = data.finaleText().isBlank() ? DEFAULT_FINALE_TEXT : data.finaleText();
        if (!CANONICAL_SOLUTION.equals(data.solutionName()) || !explanation.equals(data.finaleText())) {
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
                + "§eAvsløring låst til 24. desember 2026 (Europe/Oslo).\n"
                + "§7Bruk §f/jul admin fasit reveal §7på julaften for å publisere forklaringen."), false);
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
                + "Avsløring er fortsatt låst til 24. desember."),
            false);
        return 1;
    }

    public static int adminRevealStatus(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        ensureCanonicalFinale(data);
        if (!isRevealDate()) {
            source.sendFailure(Component.literal(
                "§cFasiten er låst for alle, også administratorer. Den kan først åpnes 24. desember 2026 (Europe/Oslo)."));
            return 0;
        }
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

    public static boolean isRevealDate() {
        return !LocalDate.now(NORWAY).isBefore(REVEAL_DATE);
    }
}
