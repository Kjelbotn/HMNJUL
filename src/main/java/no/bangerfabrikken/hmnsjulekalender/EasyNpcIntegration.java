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
    private static final ResourceLocation RECORD_INTERVIEW_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_interview");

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
        ActionRegistry.register(RECORD_INTERVIEW_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && !arguments.isEmpty()) {
                int previousChapter = chapterFor(player);
                MysterySavedData.get(player.serverLevel()).recordInterview(player, arguments.get(0));
                notifyChapterAdvance(player, previousChapter);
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
            || !data.hasEvidence(player, "hms_logg")) return 1;
        if (!data.hasInterview(player, "nerdomega_konfronter_logg")
            || !data.hasEvidence(player, "vitne_notat")) return 2;
        if (!data.hasInterview(player, "lfpsas_topic_0")
            || !data.hasEvidence(player, "skisse")) return 3;
        if (!data.hasInterview(player, "xapham_konfronter_skisse")
            || !data.hasEvidence(player, "melding")
            || !data.hasEvidence(player, "inventar")) return 4;
        return 5;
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
            case 2 -> "§aNytt kapittel: §fOppsøk NerdOmega. Han står utenfor fjøset sitt. Spør ham om vedlikeholdsloggen, og vis ham hms_logg-beviset.";
            case 3 -> "§aNytt kapittel: §fOppsøk LFPSAS utenfor huset hennes. Spør hva hun har observert, og vis henne vitne-notatet.";
            case 4 -> "§aNytt kapittel: §fOppsøk Xapham utenfor basen hans. Konfronter ham med skissen av HMS HQ.";
            case 5 -> "§aNytt kapittel: §fOppsøk RockThatClock i 4. etasje i HMS HQ. Spør ham om HMS, nedleggelsen og hva som skjedde før den.";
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
        if (dialogs == null || dialogs.hasDialog()) {
            return;
        }

        String name = easyNPC.getEntity().getName().getString();
        DialogDataSet conversation = createConversation(name);
        dialogData.setDialogDataSet(conversation);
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
            greeting = "Jeg har full kontroll på situasjonen. Vi har tre mistenkte. Fire? Nettopp. Saken er mer alvorlig enn jeg trodde. Hva vil du vite?";
            topics = new String[][] {
                {"Hva vet politiet?", "Vi har sikret HMS HQ og startet en gjennomgang av det vi vet. Ikke trekk konklusjoner før du har undersøkt sporene selv."},
                {"Hvem er mistenkt?", "Vi snakker med alle som kan bidra. Ingen skal dømmes på grunnlag av rykter eller dårlig magefølelse."},
                {"Hva skal jeg gjøre?", "Start med å undersøke HMS HQ. Se etter vedlikeholdsloggen. Når du har funnet den, kom tilbake til meg på politistasjonen. Da kan du ta loggen med til NerdOmega, som står utenfor fjøset sitt."},
                {"Hvordan går etterforskningen?", "Jeg har full kontroll. Bortsett fra at jeg må telle de mistenkte en gang til."}
            };
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "Jeg har allerede analysert saken fra alle tenkelige vinkler. Faktisk har jeg en teori som forklarer nesten alt. Jeg mangler bare noen få detaljer.";
            topics = new String[][] {
                {"Hva er teorien din?", "Jeg vil ikke dele en uferdig analyse. Men jeg kan si at tidslinjen er viktigere enn folk tror. Har du funnet det håndskrevne notatet, bør du ta det med til LFPSAS. Hun står utenfor huset sitt."},
                {"Hva vet du om HMS?", "HMS hadde en tendens til å ville ha kontroll på alt. Det er relevant, men ikke nødvendigvis på den måten du tror."},
                {"Har du et alibi?", "Jeg kan dokumentere hva jeg gjorde. Spørsmålet er om du har tenkt å kontrollere det ordentlig."},
                {"Hva synes du om Proxmiozz?", "Han er etterforskningsleder. Det betyr ikke automatisk at han har forstått alle detaljene."}
            };
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Endelig noen som spør før de bestemmer seg for hvem som er skyldig. Jeg har observert en del, men du må stille de riktige spørsmålene.";
            topics = new String[][] {
                {"Hva har du observert?", "Jeg vil helst skille det jeg faktisk så, fra det andre har fortalt meg. Har du undersøkt notatet? Neste steg er å finne skissen av HMS HQ og ta den med til Xapham. Han står utenfor basen sin."},
                {"Hva tenker du om de andre?", "Alle virker litt for opptatt av å forklare seg. Det betyr ikke at alle skjuler det samme."},
                {"Har du snakket med HMS?", "Jeg har noen minner fra den siste tiden før hendelsen. Jeg vil ikke blande dem med rykter."},
                {"Kan du hjelpe meg videre?", "Sammenlign forklaringene. Hvis to personer beskriver samme hendelse forskjellig, undersøk hvorfor."}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Hvorfor ser alle på meg? Jeg har allerede forklart meg. Jeg fulgte med på det som skjedde, og jeg husker detaljene.";
            topics = new String[][] {
                {"Hvor var du den kvelden?", "Jeg har forklart hvor jeg var. Hvis du mener noe ikke stemmer, får du vise meg hvilket bevis du bygger det på. Se nøye på skissen av HMS HQ. Når du har funnet den, kan vi snakke om markeringen."},
                {"Hvorfor er du så nervøs?", "Jeg er ikke nervøs. Jeg er lei av at folk bestemmer seg før de har undersøkt noe."},
                {"Hva vet du om HMS HQ?", "Jeg kjenner området. Det betyr ikke at jeg hadde noe med det som skjedde å gjøre."},
                {"Har du noe å skjule?", "Alle har ting de ikke ønsker å dele med hele serveren. Det gjør dem ikke automatisk skyldige."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "RockThatClock: «Du vil vite hva som skjedde med HMS? Det er et lengre svar enn folk tror. Jeg kan fortelle deg om historien og nedleggelsen, men du må skille mellom det vi vet og det folk antar.»";
            topics = new String[][] {
                {"Hvor ble det av HMS?", "HMS forsvant ikke over natten, selv om det kunne se sånn ut utenfra. Aktiviteten ble gradvis mindre, og til slutt var det ikke lenger grunnlag for å drive videre slik vi hadde gjort. Det finnes flere versjoner av hvorfor det skjedde, så jeg vil at du undersøker dokumentene før du bestemmer deg for hvilken forklaring du tror på."},
                {"Hvorfor ble HMS plutselig nedlagt?", "Det som virket plutselig for medlemmene, hadde bygget seg opp over tid. Det handlet om drift, ansvar og beslutninger som ikke ble kommunisert godt nok. Men tidspunktet for den endelige beslutningen er fortsatt viktig. Se etter hvem som visste hva – og når."},
                {"Hvem bestemte at HMS skulle legges ned?", "Det var ikke én enkel beskjed som forklarer alt. Flere samtaler og vurderinger lå bak. Jeg vil ikke peke ut noen uten dokumentasjon. Finn ut hvem som hadde tilgang til informasjonen, og sammenlign forklaringene deres."},
                {"Var det noe som skjedde rett før nedleggelsen?", "Ja, det var aktivitet i kulissene som ikke alle kjente til. Noen ting ble skrevet ned, andre ble bare sagt muntlig. Hvis du finner en melding eller en logg, bør du kontrollere klokkeslettene mot hverandre."},
                {"Hva betydde HMS for dere?", "HMS var mer enn et navn eller en server. Det var folk, prosjekter og et fellesskap. Derfor reagerte noen sterkt da det tok slutt. Men følelser er ikke bevis – bruk dem som grunn til å stille spørsmål, ikke som svar."},
                {"Hva skjuler du om HMS?", "Jeg skjuler ikke en ferdig løsning for deg. Jeg vet at det finnes hull i historien, og jeg vet at enkelte detaljer er blitt tolket litt for raskt. Hvis du vil forstå hva som skjedde, må du sette sammen bevisene selv."}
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
        DialogDataEntry main = new DialogDataEntry("default", displayName, greeting);
        for (int i = 0; i < topics.length; i++) {
            String label = "topic_" + i;
            String interviewId = npcId + "_topic_" + i;
            main.setDialogButton(openDialogButton(topics[i][0], label, interviewId, null));
            DialogDataEntry answer = new DialogDataEntry(label, displayName, topics[i][1]);
            answer.setDialogButton(openDialogButton("Tilbake til spørsmålene", "default", null, null));
            answer.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
            dialogs.addDialog(answer);
        }

        switch (npcId) {
            case "proximozz" -> {
                addEvidenceTopic(dialogs, main, displayName, npcId, "vaktliste",
                    "Jeg fant vaktlisten.", "Vaktlisten skal gi oss oversikt, men denne kopien er endret. Jeg vil vite hvem som ba om endringen før jeg trekker noen konklusjon.",
                    "konfronter_vaktliste");
                addEvidenceTopic(dialogs, main, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "En levering til HMS HQ er ikke automatisk mistenkelig. Men vi må finne ut hvem som tok imot den og om tidspunktet passer med resten av loggen.",
                    "konfronter_leveranse");
            }
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, main, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "Det interessante er ikke bare hvem som signerte. Vi må kontrollere om klokkeslettet kan stemme med de andre kildene.",
                    "konfronter_logg");
                addEvidenceTopic(dialogs, main, displayName, npcId, "analyse",
                    "Jeg fant den uferdige analysen.", "Endelig noe konkret! Men to tidslinjer betyr ikke at den ene automatisk er løgn. Vi må finne den uavhengige kilden som skiller dem.",
                    "konfronter_analyse");
            }
            case "lfpsas" -> {
                addEvidenceTopic(dialogs, main, displayName, npcId, "vitne_notat",
                    "Jeg fant et håndskrevet notat.", "Jeg kjenner igjen måten det er formulert på, men jeg vil ikke påstå mer enn jeg faktisk husker. Spør meg om detaljene, ikke om ryktene.",
                    "konfronter_notat");
                addEvidenceTopic(dialogs, main, displayName, npcId, "inventar",
                    "Jeg fant inventarlisten.", "Jeg husker at det var snakk om at noe ikke stemte med oversikten. Men vi må finne ut om det var en gammel kopi eller en faktisk endring.",
                    "konfronter_inventar");
            }
            case "xapham" -> {
                addEvidenceTopic(dialogs, main, displayName, npcId, "skisse",
                    "Jeg fant skissen av HMS HQ.", "Ja, jeg kjenner igjen skissen. Det er ikke ulovlig å tegne et kart. Spørsmålet er hvem som laget markeringen og hvorfor.",
                    "konfronter_skisse");
                addEvidenceTopic(dialogs, main, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "Jeg vet ikke hvem som tok imot pakken. Hvis du tror jeg vet mer, må du vise meg noe som faktisk knytter meg til leveransen.",
                    "konfronter_leveranse");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, main, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.", "Meldingen ber deg kontrollere klokkeslettene. Ikke stol blindt på en klokke bare fordi den står i en logg.",
                    "konfronter_melding");
                addEvidenceTopic(dialogs, main, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "En logg kan være nyttig, men den forteller ikke hele historien alene. Sjekk om noen andre kilder støtter tidspunktet.",
                    "konfronter_logg");
            }
            default -> { }
        }
        main.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(main);
        return dialogs;
    }

    private static void addEvidenceTopic(
        DialogDataSet dialogs, DialogDataEntry main, String npcName, String npcId,
        String evidenceId, String question, String answerText, String interviewSuffix) {
        String label = "evidence_" + evidenceId;
        DialogDataEntry answer = new DialogDataEntry(label, npcName, answerText);
        answer.setDialogButton(openDialogButton("Tilbake til spørsmålene", "default", null, null));
        answer.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(answer);

        DialogButtonEntry button = openDialogButton(
            question, label, npcId + "_" + interviewSuffix, evidenceId);
        main.setDialogButton(button);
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
