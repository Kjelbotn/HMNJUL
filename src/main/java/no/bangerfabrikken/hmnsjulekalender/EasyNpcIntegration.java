package no.bangerfabrikken.hmnsjulekalender;

import de.markusbordihn.easynpc.api.action.ActionRegistry;
import de.markusbordihn.easynpc.api.condition.ConditionRegistry;
import de.markusbordihn.easynpc.api.event.EasyNPCEventRegistry;
import de.markusbordihn.easynpc.api.event.EntityLifecycleListener;
import de.markusbordihn.easynpc.api.handler.EasyNPCAttributeHandler;
import de.markusbordihn.easynpc.data.attribute.CombatAttributeType;
import de.markusbordihn.easynpc.data.attribute.InteractionAttributeType;
import de.markusbordihn.easynpc.data.condition.ConditionDataEntry;
import de.markusbordihn.easynpc.data.display.DisplayAttributeEntry;
import de.markusbordihn.easynpc.data.display.DisplayAttributeType;
import de.markusbordihn.easynpc.data.action.ActionDataEntry;
import de.markusbordihn.easynpc.data.action.ActionDataSet;
import de.markusbordihn.easynpc.data.action.ActionDataType;
import de.markusbordihn.easynpc.data.dialog.DialogButtonEntry;
import de.markusbordihn.easynpc.data.dialog.DialogButtonType;
import de.markusbordihn.easynpc.data.dialog.DialogButtonConditionMode;
import de.markusbordihn.easynpc.data.dialog.DialogOptionsData;
import de.markusbordihn.easynpc.data.dialog.DialogDataEntry;
import de.markusbordihn.easynpc.data.dialog.DialogDataSet;
import de.markusbordihn.easynpc.data.npc.NPCRemovalReason;
import de.markusbordihn.easynpc.data.visibility.VisibilityConditionSet;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import de.markusbordihn.easynpc.entity.easynpc.data.DialogDataCapable;
import de.markusbordihn.easynpc.entity.easynpc.data.DisplayAttributeDataCapable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Connects the mystery's player sessions to Easy NPC's own visibility and dialog systems.
 *
 * <p>NPCs are explicitly opted in by an administrator using /jul admin npc bind. Other Easy NPC
 * characters on the server are never modified.
 */
public final class EasyNpcIntegration {
    public static final String NPC_TAG = "hmns_julekalender_npc";
    private static final ResourceLocation JUL_ACTIVE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "jul_active");
    private static final ResourceLocation EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_evidence");
    private static final ResourceLocation INTERVIEW_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_interview");
    private static final ResourceLocation CHAPTER_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "chapter_unlocked");
    private static final ResourceLocation PRESENTABLE_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_can_be_presented");
    private static final ResourceLocation PRESENTED_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_already_presented");
    private static final ResourceLocation RECORD_INTERVIEW_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_interview");
    private static final ResourceLocation RECORD_EVIDENCE_DELIVERY_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_evidence_delivery");

    private EasyNpcIntegration() {}

    public static void register() {
        ConditionRegistry.register(JUL_ACTIVE_CONDITION,
            (condition, player, npcContext) -> JulModeService.isActive(player));
        ConditionRegistry.register(EVIDENCE_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && MysterySavedData.get(player.serverLevel()).hasEvidence(player, condition.customData()));
        ConditionRegistry.register(INTERVIEW_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && MysterySavedData.get(player.serverLevel()).hasInterview(player, condition.customData()));
        ConditionRegistry.register(CHAPTER_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && isNpcUnlocked(player, condition.customData()));
        ConditionRegistry.register(PRESENTABLE_EVIDENCE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            if (pair.length != 2) return false;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return data.hasEvidence(player, pair[1])
                && !data.hasEvidenceDelivery(player, pair[0], pair[1]);
        });
        ConditionRegistry.register(PRESENTED_EVIDENCE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            return pair.length == 2
                && MysterySavedData.get(player.serverLevel()).hasEvidenceDelivery(player, pair[0], pair[1]);
        });
        ActionRegistry.register(RECORD_EVIDENCE_DELIVERY_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.size() < 3) return;
            String npcId = arguments.get(0);
            String evidenceId = arguments.get(1);
            String interviewId = arguments.get(2);
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            if (!data.hasEvidence(player, evidenceId)) return;
            int previousChapter = chapterFor(player);
            boolean firstPresentation = data.recordEvidenceDelivery(player, npcId, evidenceId);
            data.recordInterview(player, interviewId);
            if (firstPresentation) {
                player.displayClientMessage(Component.literal(
                    "§aBeviset er lagt fram for §f" + npcDisplayName(npcId)
                        + "§a. Reaksjonen er lagret i etterforskningsmappen."),
                    false);
            }
            notifyChapterAdvance(player, previousChapter);
            VirtualEvidenceService.sync(player, true);
        });
        ActionRegistry.register(RECORD_INTERVIEW_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && !arguments.isEmpty()) {
                int previousChapter = chapterFor(player);
                MysterySavedData.get(player.serverLevel()).recordInterview(player, arguments.get(0));
                notifyChapterAdvance(player, previousChapter);
                VirtualEvidenceService.sync(player, true);
            }
        });

        EasyNPCEventRegistry.registerEntityLifecycleListener(new EntityLifecycleListener() {
            @Override
            public void onNPCSpawned(EasyNPC<?> easyNPC) {
                if (easyNPC.getEntity().getTags().contains(NPC_TAG)) {
                    configure(easyNPC);
                }
            }

            @Override
            public void onNPCRemoved(EasyNPC<?> easyNPC, NPCRemovalReason removalReason) {
                // The tag and visibility condition are saved with the NPC and restored on reload.
            }
        });
    }

    public static int bind(CommandSourceStack source, Collection<? extends Entity> targets) {
        if (!(source.getEntity() instanceof ServerPlayer)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }

        int bound = 0;
        int skipped = 0;
        for (Entity entity : targets) {
            if (entity instanceof EasyNPC<?> easyNPC) {
                easyNPC.getEntity().addTag(NPC_TAG);
                configure(easyNPC);
                bound++;
            } else {
                skipped++;
            }
        }

        final int configured = bound;
        final int ignored = skipped;
        if (configured > 0) {
            source.sendSuccess(() -> Component.literal(
                "§aKoblet " + configured + " Easy NPC-karakter(er) til Julemysteriet. "
                    + "De er nå skjult for spillere uten aktiv /jul-modus, og har fått en startdialog dersom de manglet dialog."), false);
        }
        if (ignored > 0 || configured == 0) {
            source.sendFailure(Component.literal(
                "§e" + ignored + " valgt(e) entitet(er) ble hoppet over. Velg Easy NPC-figurer, ikke vanlige mobs."));
        }
        return configured;
    }

    private static void configure(EasyNPC<?> easyNPC) {
        // These characters must never damage, attack, or physically shove normal players.
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_INVULNERABLE, true);
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_ATTACKABLE_BY_PLAYERS, false);
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_ATTACKABLE_BY_MONSTERS, false);
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_ATTACKABLE_BY_FACTIONS, false);
        EasyNPCAttributeHandler.setInteractionAttribute(
            easyNPC, InteractionAttributeType.IS_PUSHABLE, false);
        EasyNPCAttributeHandler.setInteractionAttribute(
            easyNPC, InteractionAttributeType.PUSH_ENTITIES, false);
        EasyNPCAttributeHandler.setInteractionAttribute(
            easyNPC, InteractionAttributeType.CAN_BE_HIT_BY_PROJECTILE, false);

        DisplayAttributeDataCapable<?> displayData = easyNPC.getEasyNPCDisplayAttributeData();
        if (displayData != null) {
            displayData.setDisplayAttributeData(
                displayData.getDisplayAttributeData().withAttribute(
                    DisplayAttributeType.INTERACTION_WHEN_INVISIBLE,
                    new DisplayAttributeEntry(false)));

            VisibilityConditionSet current = displayData.getVisibilityConditionSet();
            List<ConditionDataEntry> conditions = new ArrayList<>(current.conditions());
            boolean alreadyAdded = conditions.stream()
                .anyMatch(entry -> JUL_ACTIVE_CONDITION.equals(entry.customConditionId()));
            if (!alreadyAdded) {
                conditions.add(new ConditionDataEntry(JUL_ACTIVE_CONDITION));
            }
            String npcKey = npcKey(easyNPC.getEntity().getName().getString());
            if (npcKey != null && conditions.stream().noneMatch(entry ->
                CHAPTER_CONDITION.equals(entry.customConditionId())
                    && entry.hasCustomData() && npcKey.equals(entry.customData()))) {
                conditions.add(new ConditionDataEntry(CHAPTER_CONDITION).withCustomData(npcKey));
            }
            displayData.setVisibilityConditionSet(new VisibilityConditionSet(conditions));
        }

        ensureOpeningDialog(easyNPC);
    }

    /** Returns the highest chapter currently unlocked by this player's own evidence and interviews. */
    public static int chapterFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return 0;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasInterview(player, "proximozz_topic_2")
            || !data.hasEvidence(player, "vaktliste")
            || !data.hasEvidenceDelivery(player, "proximozz", "vaktliste")
            || !data.hasEvidence(player, "hms_logg")) return 1;
        if (!data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            || !data.hasEvidence(player, "analyse")
            || !data.hasEvidenceDelivery(player, "nerdomega", "analyse")
            || !data.hasEvidence(player, "vitne_notat")) return 2;
        if (!data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
            || !data.hasEvidence(player, "inventar")
            || !data.hasEvidenceDelivery(player, "lfpsas", "inventar")
            || !data.hasEvidence(player, "skisse")) return 3;
        if (!data.hasEvidenceDelivery(player, "xapham", "skisse")
            || !data.hasEvidence(player, "leveranse")
            || !data.hasEvidenceDelivery(player, "xapham", "leveranse")
            || !data.hasEvidence(player, "melding")) return 4;
        return 5;
    }

    /** A single concrete next step for the player's own investigation. */
    public static String objectiveFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) {
            return "Start etterforskningen med /jul, og oppsøk Proxmiozz på politistasjonen.";
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasInterview(player, "proximozz_topic_2")) {
            return "Oppsøk Proxmiozz på politistasjonen og spør hva du skal gjøre først.";
        }
        if (!data.hasEvidence(player, "vaktliste")) {
            return "Undersøk politistasjonen og finn vaktlisten.";
        }
        if (!data.hasEvidenceDelivery(player, "proximozz", "vaktliste")) {
            return "Gå til Proxmiozz på politistasjonen og legg fram vaktlisten.";
        }
        if (!data.hasEvidence(player, "hms_logg")) {
            return "Gå til HMS HQ og finn vedlikeholdsloggen.";
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")) {
            return "Oppsøk NerdOmega utenfor fjøset og legg fram vedlikeholdsloggen.";
        }
        if (!data.hasEvidence(player, "analyse")) {
            return "Finn NerdOmegas uferdige analyse. Den inneholder to mulige tidslinjer.";
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "analyse")) {
            return "Ta den uferdige analysen med til NerdOmega utenfor fjøset.";
        }
        if (!data.hasEvidence(player, "vitne_notat")) {
            return "Finn det håndskrevne vitnenotatet. Det kan kontrollere NerdOmegas tidslinjer.";
        }
        if (!data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")) {
            return "Oppsøk LFPSAS utenfor huset hennes og legg fram vitnenotatet.";
        }
        if (!data.hasEvidence(player, "inventar")) {
            return "Finn inventarlisten i HMS HQ.";
        }
        if (!data.hasEvidenceDelivery(player, "lfpsas", "inventar")) {
            return "Vis inventarlisten til LFPSAS utenfor huset hennes.";
        }
        if (!data.hasEvidence(player, "skisse")) {
            return "Finn skissen av HMS HQ. Den har en markering som må forklares.";
        }
        if (!data.hasEvidenceDelivery(player, "xapham", "skisse")) {
            return "Oppsøk Xapham utenfor basen hans og legg fram skissen.";
        }
        if (!data.hasEvidence(player, "leveranse")) {
            return "Finn leveringskvitteringen ved området rundt HMS HQ.";
        }
        if (!data.hasEvidenceDelivery(player, "xapham", "leveranse")) {
            return "Vis leveringskvitteringen til Xapham utenfor basen hans.";
        }
        if (!data.hasEvidence(player, "melding")) {
            return "Finn den avbrutte meldingen på politistasjonen.";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "melding")) {
            return "Gå til 4. etasje i HMS HQ og vis meldingen til RockThatClock.";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "hms_logg")) {
            return "Vis også vedlikeholdsloggen til RockThatClock i 4. etasje.";
        }
        return "Sammenlign forklaringene og lever teorien din med /jul teori <navn>. Ingen får vite fasiten før julaften.";
    }

    public static String displayNameForCommand(String npcId) {
        return npcDisplayName(npcId);
    }

    private static String npcDisplayName(String npcId) {
        return switch (npcId) {
            case "proximozz" -> "Proxmiozz";
            case "nerdomega" -> "NerdOmega";
            case "lfpsas" -> "LFPSAS";
            case "xapham" -> "Xapham";
            case "hms" -> "RockThatClock";
            default -> "etterforskeren";
        };
    }

    private static String npcKey(String name) {
        String normalized = name.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        if (normalized.contains("proxmiozz")) return "proximozz";
        if (normalized.contains("nerdomega")) return "nerdomega";
        if (normalized.contains("lfpsas")) return "lfpsas";
        if (normalized.contains("xapham")) return "xapham";
        if (normalized.contains("rockthatclock") || normalized.equals("hms")) return "hms";
        return null;
    }

    private static boolean isNpcUnlocked(ServerPlayer player, String npcId) {
        int chapter = chapterFor(player);
        return switch (npcId) {
            case "proximozz" -> chapter >= 1;
            case "nerdomega" -> chapter >= 2;
            case "lfpsas" -> chapter >= 3;
            case "xapham" -> chapter >= 4;
            case "hms" -> chapter >= 5;
            default -> true;
        };
    }

    public static void notifyChapterAdvance(ServerPlayer player, int previousChapter) {
        int currentChapter = chapterFor(player);
        if (currentChapter <= previousChapter) return;
        String message = switch (currentChapter) {
            case 2 -> "§aNytt kapittel: §fNerdOmega er tilgjengelig utenfor fjøset sitt. Legg fram vedlikeholdsloggen og den uferdige analysen for ham. Finn også det håndskrevne vitnenotatet.";
            case 3 -> "§aNytt kapittel: §fLFPSAS venter utenfor huset sitt. Legg fram vitnenotatet og inventarlisten. Finn deretter skissen av HMS HQ.";
            case 4 -> "§aNytt kapittel: §fXapham står utenfor basen sin. Legg fram skissen og leveringskvitteringen. Finn den avbrutte meldingen.";
            case 5 -> "§aNytt kapittel: §fRockThatClock er tilgjengelig i 4. etasje i HMS HQ. Legg fram meldingen og vedlikeholdsloggen for ham.";
            default -> "§aDu har kommet videre i etterforskningen.";
        };
        player.displayClientMessage(Component.literal(message), false);
    }

    private static void ensureOpeningDialog(EasyNPC<?> easyNPC) {
        DialogDataCapable<?> dialogData = easyNPC.getEasyNPCDialogData();
        if (dialogData == null) {
            return;
        }

        DialogDataSet dialogs = dialogData.getDialogDataSet();
        if (dialogs == null) {
            return;
        }

        String name = easyNPC.getEntity().getName().getString();
        DialogDataEntry openingDialog = dialogs.getDialog("default");
        boolean generatedByMystery = openingDialog != null
            && (openingDialog.hasDialogButton("topic_0_button")
                || openingDialog.hasDialogButton("jul_questions_1_button"));

        // Refresh dialogs created by earlier HMN Julekalender versions, but never overwrite
        // an administrator-authored Easy NPC conversation.
        if (!dialogs.hasDialog() || generatedByMystery) {
            dialogData.setDialogDataSet(createConversation(name));
        }
    }

    /**
     * Creates a small, genuinely clickable conversation tree using Easy NPC's native
     * named-dialog actions. Existing administrator-authored dialog trees are never replaced.
     */
    private static DialogDataSet createConversation(String displayName) {
        String normalized = displayName.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        String npcId;
        String greeting;
        String[][] topics;

        if (normalized.contains("proxmiozz")) {
            npcId = "proximozz";
            greeting = "Jeg har full kontroll på situasjonen. Vi har tre mistenkte. Fire? Nettopp. Saken er mer alvorlig enn jeg trodde. Og før du spør: Jeg har telt dem to ganger. Hva vil du vite?";
            topics = new String[][] {
                {"Hva vet politiet?", "HMS er funnet død, men tidspunktet for hendelsen er uklart. Vi har dokumenter som motsier hverandre. Jeg vil ikke at vi arresterer noen fordi de virker mistenkelige. Vi trenger bevis som kan kontrolleres."},
                {"Hvorfor er vaktlisten viktig?", "Den viser hvem som skulle ha tilgang til HMS HQ. Men en kopi er endret etter at den ble skrevet ut. Finn den og legg den fram for meg. En endring er et spor – ikke et bevis på hvem som gjorde den."},
                {"Hva skal jeg gjøre først?", "Undersøk politistasjonen og finn vaktlisten. Deretter går du til HMS HQ og leter etter vedlikeholdsloggen. Når du har begge deler, kom tilbake hit og legg fram vaktlisten. Da kan vi sammenligne hvem som skulle være hvor."},
                {"Hvordan går etterforskningen?", "Jeg har full kontroll. Bortsett fra at noen har lagt fire mistenkte i saken, mens rapportskjemaet mitt bare har plass til tre."}
            };
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "Endelig. En person som kommer med dokumentasjon i stedet for magefølelse. Jeg har laget to tidslinjer. Begge ser riktige ut – og det er nettopp problemet.";
            topics = new String[][] {
                {"Hva er problemet med tidslinjen?", "Jeg trenger vedlikeholdsloggen før jeg kan vise deg hvor avviket ligger. Se etter notatene, signaturen og rekkefølgen på oppføringene. Ikke anta at et klokkeslett er riktig bare fordi det står på papir."},
                {"Hvorfor laget du to tidslinjer?", "Fordi loggen og det folk husker ikke passer sammen. I den ene tidslinjen stoler vi på loggen. I den andre stoler vi på observasjonene. Vi trenger en uavhengig opplysning for å velge mellom dem."},
                {"Hva vet du om HMS?", "HMS var nøye med rutiner, men rutinene ble ikke alltid fulgt likt av alle. Jeg vil helst bevise hva som skjedde, ikke fylle hullene med personlighet."},
                {"Hva synes du om Proxmiozz?", "Han er god til å sikre et åsted. Tall er en annen sak. Jeg har sett ham telle de samme tre papirene fire ganger."}
            };
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Jeg vil gjerne hjelpe, men jeg vil ikke at det jeg husker skal bli gjort om til et sikkert klokkeslett. Jeg kan fortelle hva jeg så – og hva jeg ikke så.";
            topics = new String[][] {
                {"Hva husker du fra den kvelden?", "Jeg husker at lyset i fjerde etasje fortsatt var på etter at bygget skulle være tomt. Jeg så en skikkelse ved trappen, men avstanden var for stor til at jeg kunne kjenne personen igjen. Jeg skrev ned observasjonen fordi tidspunktet var usikkert."},
                {"Hvorfor skrev du notatet?", "Jeg ville at noen skulle sjekke observasjonen mot andre kilder. Jeg skrev ikke ned et navn, og jeg vil ikke at noen skal late som om jeg gjorde det."},
                {"Hva tenker du om de andre?", "Alle har fortalt litt forskjellige versjoner. Jeg kan ikke fortelle deg hvem som lyver. Jeg kan bare si hva jeg selv opplevde."},
                {"Kan du hjelpe meg videre?", "Se på inventarlisten. Hvis noe er ført ut eller inn uten signatur, kan det si noe om hvem som hadde tilgang. Etterpå bør du ta skissen med til Xapham."}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Jeg visste at denne saken kom til å ende med at noen sto utenfor basen min og stilte spørsmål. Jeg har ingenting å skjule, men jeg gidder ikke svare på løse anklager.";
            topics = new String[][] {
                {"Hvorfor laget du skissen?", "Jeg tegnet en oversikt over HMS HQ for å vise hvor noen av rommene lå. Men jeg tegnet ikke den røde markeringen. Den er lagt til etterpå."},
                {"Hva vet du om leveransen?", "Jeg hjalp til med å flytte en pakke ved varemottaket. Jeg fikk beskjed om at den skulle videre inn i bygget. Jeg åpnet den ikke, og jeg skrev ikke under som mottaker."},
                {"Hvor var du den kvelden?", "Jeg var innom HMS HQ, men det betyr ikke at jeg var der da hendelsen skjedde. Bruk vaktlisten og tidslinjen hvis du vil kontrollere det."},
                {"Har du noe å skjule?", "Jeg har ikke tenkt å gjette på hva som lå i en pakke jeg ikke åpnet. Finn kvitteringen, så kan vi snakke om det som faktisk står der."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "Du har kommet langt. Nå vil du vite hva som faktisk skjedde med HMS. Jeg kan fortelle deg hva jeg vet om historien og rutinene, men du må skille mellom en forklaring og et bevis.";
            topics = new String[][] {
                {"Hvorfor ble HMS lagt ned?", "Nedleggelsen hadde bygget seg opp over tid. Det handlet om drift, ansvar og beslutninger som ikke ble kommunisert godt nok. Men saken du etterforsker gjelder den siste kvelden – og tidspunktet for hendelsene er fortsatt uklart."},
                {"Hvorfor er klokkeslettene viktige?", "Fordi ikke alle klokker viste det samme. En logg kan registrere når en handling ble skrevet inn, ikke nødvendigvis når den skjedde. Du må sammenligne dokumentene og se etter uavhengige bekreftelser."},
                {"Hvem hadde tilgang til HMS HQ?", "Det var flere med legitim tilgang. Vaktlisten viser hvem som skulle ha vært der, men den viser ikke nødvendigvis hvem som faktisk var der. Inventarlisten og skissen kan hjelpe deg å forstå hvilke områder som var tilgjengelige."},
                {"Hva vet du om den avbrutte meldingen?", "Den minner meg om en intern advarsel: ikke bruk det første klokkeslettet du finner som fasit. Jeg kan ikke bekrefte hvem som skrev meldingen. Men rådet er fornuftig – kontroller tidslinjen mot vitneopplysningene."},
                {"Hva betydde HMS for dere?", "HMS var mer enn et navn eller en server. Det var folk, prosjekter og et fellesskap. Derfor reagerte noen sterkt da det tok slutt. Følelser kan forklare motiv, men de beviser ikke handling."},
                {"Hva skjuler du om HMS?", "Jeg kommer ikke til å gi deg en ferdig løsning. Du har dokumentene, vitneforklaringene og forklaringene fra de andre. Sammenlign dem. Når du mener du kan forklare både tidslinjen og de fysiske sporene, leverer du teorien din."}
            };
        } else {
            npcId = "vitne";
            greeting = "Jeg vet kanskje noe om det som har skjedd. Hva vil du spørre om?";
            topics = new String[][] {
                {"Hva vet du?", "Jeg vil ikke gjette. Du bør snakke med de andre og undersøke åstedet."},
                {"Kan du hjelpe meg?", "Se etter detaljer som kan bekrefte eller motsi det folk forteller deg."}
            };
        }

        DialogDataSet dialogs = new DialogDataSet();
        DialogDataEntry main = createDialogEntry("default", displayName, greeting);
        DialogDataEntry evidenceMenu = createDialogEntry(
            "jul_evidence", displayName, "Hvilke dokumenter vil du legge fram?");

        main.setDialogButton(openDialogButton(
            "Still spørsmål", "jul_questions_1", null, null));
        main.setDialogButton(openDialogButton(
            "Legg fram bevis", "jul_evidence", null, null));
        main.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));

        // Easy NPC's dialog screen supports at most six buttons per page. Keep the
        // main menu, questions and evidence in separate screens so choices never overlap.
        final int questionsPerPage = 4;
        int pageCount = (topics.length + questionsPerPage - 1) / questionsPerPage;
        for (int page = 0; page < pageCount; page++) {
            String pageLabel = "jul_questions_" + (page + 1);
            DialogDataEntry questionMenu = createDialogEntry(
                pageLabel, displayName, page == 0
                    ? "Hva vil du spørre meg om?"
                    : "Her er flere spørsmål du kan stille.");

            int firstTopic = page * questionsPerPage;
            int lastTopic = Math.min(topics.length, firstTopic + questionsPerPage);
            for (int i = firstTopic; i < lastTopic; i++) {
                String answerLabel = "jul_topic_" + i;
                String interviewId = npcId + "_topic_" + i;

                questionMenu.setDialogButton(openDialogButton(
                    topics[i][0], answerLabel, interviewId, null));

                DialogDataEntry answer = createDialogEntry(
                    answerLabel, displayName, topics[i][1]);
                answer.setDialogButton(openDialogButton(
                    "Tilbake til spørsmålene", pageLabel, null, null));
                answer.setDialogButton(new DialogButtonEntry(
                    "Avslutt samtalen", DialogButtonType.CLOSE));
                dialogs.addDialog(answer);
            }

            if (page + 1 < pageCount) {
                questionMenu.setDialogButton(openDialogButton(
                    "Flere spørsmål", "jul_questions_" + (page + 2), null, null));
            }
            if (page > 0) {
                questionMenu.setDialogButton(openDialogButton(
                    "Forrige spørsmål", "jul_questions_" + page, null, null));
            }
            questionMenu.setDialogButton(openDialogButton(
                "Tilbake til hovedmenyen", "default", null, null));
            dialogs.addDialog(questionMenu);
        }

        evidenceMenu.setDialogButton(openDialogButton(
            "Tilbake til hovedmenyen", "default", null, null));
        evidenceMenu.setDialogButton(new DialogButtonEntry(
            "Avslutt samtalen", DialogButtonType.CLOSE));

        switch (npcId) {
            case "proximozz" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vaktliste",
                    "Jeg fant vaktlisten.", "Denne kopien er endret etter utskrift, men den mangler initialer. Jeg kan kontrollere den mot originalen. Inntil videre beviser den at oversikten er endret – ikke hvem som gjorde det.",
                    "konfronter_vaktliste");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "Kvitteringen bekrefter at pakken kom til varemottaket, men mottakerfeltet er uleselig. Et stempel viser at den ble levert til bygget, ikke hvem som tok den videre. Spør Xapham – han kan ha sett selve pakken.",
                    "konfronter_leveranse");
            }
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "Denne oppføringen plasserer HMS i bygget etter at det ifølge vaktlisten skulle være tomt. Det beviser ikke at loggen er falsk – oppføringen kan være skrevet senere, eller klokken kan ha vist feil. Derfor trenger vi analysen og et uavhengig vitne.",
                    "konfronter_logg");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "analyse",
                    "Jeg fant den uferdige analysen.", "Her er problemet: Den ene tidslinjen bygger på vedlikeholdsloggen, den andre på det folk husker. Begge kan være feil. Notatet fra LFPSAS er den uavhengige kilden vi mangler. Finn det og be henne forklare hva hun faktisk observerte.",
                    "konfronter_analyse");
            }
            case "lfpsas" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vitne_notat",
                    "Jeg fant et håndskrevet notat.", "Dette er notatet mitt. Jeg skrev det fordi jeg så lys i fjerde etasje etter at bygget skulle være tomt. Jeg så en skikkelse ved trappen, men jeg kan ikke identifisere personen. Jeg skrev med vilje ikke et navn.",
                    "konfronter_notat");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "inventar",
                    "Jeg fant inventarlisten.", "Jeg husker at en adgangsbrikke ble ført tilbake i oversikten uten at noen signerte for returen. I en senere kopi er en annen brikke ført opp to ganger. Det kan være rot, men det betyr at inventarlisten ikke kan brukes som et sikkert alibi alene.",
                    "konfronter_inventar");
            }
            case "xapham" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "skisse",
                    "Jeg fant skissen av HMS HQ.", "Jeg tegnet grunnskissen for å vise rommene og adkomsten. Den røde ruten er ikke min. Den ser ut til å være lagt på etter at jeg tegnet originalen. Jeg kan ikke si hvem som gjorde det.",
                    "konfronter_skisse");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "Kvitteringen viser pakken jeg hjalp med å flytte, men mottakerfeltet er uleselig. Jeg kjenner igjen tidspunktet omtrent, ikke den nøyaktige tiden. Det passer med at klokkene kan ha vist forskjellig.",
                    "konfronter_leveranse");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.", "Jeg kjenner igjen formuleringen, men ikke hvem som skrev den. Den peker på noe viktig: klokkeslettet i en logg kan være tidspunktet systemet registrerte, ikke nødvendigvis tidspunktet handlingen skjedde. Sammenlign med LFPSAS' observasjon og vaktlisten.",
                    "konfronter_melding");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "Jeg kjenner igjen signaturen, men det beviser ikke når oppføringen ble skrevet. En logg er bare én kilde. Sammenlign den med vitnenotatet, leveringskvitteringen og opplysningene om klokkene.",
                    "konfronter_logg");
            }
            default -> { }
        }

        dialogs.addDialog(evidenceMenu);
        dialogs.addDialog(main);
        return dialogs;
    }

    private static DialogDataEntry createDialogEntry(String label, String displayName, String text) {
        DialogDataEntry dialog = new DialogDataEntry(label, displayName, "<white>" + text);
        dialog.setDialogOptions(new DialogOptionsData(
            true, true, true, null, null, null, DialogButtonConditionMode.HIDE));
        return dialog;
    }

    private static void addEvidenceTopic(
        DialogDataSet dialogs, DialogDataEntry evidenceMenu, String npcName, String npcId,
        String evidenceId, String question, String answerText, String interviewSuffix) {
        String label = "jul_evidence_" + evidenceId;
        String repeatLabel = "jul_evidence_repeat_" + evidenceId;

        DialogDataEntry answer = createDialogEntry(label, npcName, answerText);
        answer.setDialogButton(openDialogButton(
            "Tilbake til bevislisten", "jul_evidence", null, null));
        answer.setDialogButton(new DialogButtonEntry(
            "Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(answer);

        DialogDataEntry repeat = createDialogEntry(
            repeatLabel, npcName,
            "Vi har allerede lagt fram dette dokumentet. " + answerText
                + " Sammenlign dette med forklaringene fra de andre før du trekker en konklusjon.");
        repeat.setDialogButton(openDialogButton(
            "Tilbake til bevislisten", "jul_evidence", null, null));
        repeat.setDialogButton(new DialogButtonEntry(
            "Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(repeat);

        String pair = npcId + ":" + evidenceId;
        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM,
            RECORD_EVIDENCE_DELIVERY_ACTION + " " + npcId + " " + evidenceId + " "
                + npcId + "_" + interviewSuffix));
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, label));
        DialogButtonEntry deliver = new DialogButtonEntry(
            "Legg fram: " + question.replace("Jeg fant ", ""),
            "jul_present_" + evidenceId, actions);
        deliver = deliver.withConditions(Set.of(
            new ConditionDataEntry(PRESENTABLE_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(deliver);

        ActionDataSet repeatActions = new ActionDataSet();
        repeatActions.add(new ActionDataEntry(
            ActionDataType.OPEN_NAMED_DIALOG, repeatLabel));
        DialogButtonEntry revisit = new DialogButtonEntry(
            "Ta opp igjen: " + question.replace("Jeg fant ", ""),
            "jul_repeat_" + evidenceId, repeatActions);
        revisit = revisit.withConditions(Set.of(
            new ConditionDataEntry(PRESENTED_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(revisit);
    }

    private static DialogButtonEntry openDialogButton(
        String buttonText, String targetLabel, String interviewId, String requiredEvidence) {
        ActionDataSet actions = new ActionDataSet();
        if (interviewId != null) {
            actions.add(new ActionDataEntry(
                ActionDataType.CUSTOM, RECORD_INTERVIEW_ACTION + " " + interviewId));
        }
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        DialogButtonEntry button = new DialogButtonEntry(buttonText, targetLabel + "_button", actions);
        if (requiredEvidence != null) {
            button = button.withConditions(Set.of(
                new ConditionDataEntry(EVIDENCE_CONDITION).withCustomData(requiredEvidence)));
        }
        return button;
    }

}
