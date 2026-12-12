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
        ActionRegistry.register(RECORD_INTERVIEW_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && !arguments.isEmpty()) {
                MysterySavedData.get(player.serverLevel()).recordInterview(player, arguments.get(0));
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
                displayData.setVisibilityConditionSet(new VisibilityConditionSet(conditions));
            }
        }

        ensureOpeningDialog(easyNPC);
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

        if (normalized.contains("proximozz")) {
            npcId = "proximozz";
            greeting = "Jeg har full kontroll på situasjonen. Vi har tre mistenkte. Fire? Nettopp. Saken er mer alvorlig enn jeg trodde. Hva vil du vite?";
            topics = new String[][] {
                {"Hva vet politiet?", "Vi har sikret HMS HQ og startet en gjennomgang av det vi vet. Ikke trekk konklusjoner før du har undersøkt sporene selv."},
                {"Hvem er mistenkt?", "Vi snakker med alle som kan bidra. Ingen skal dømmes på grunnlag av rykter eller dårlig magefølelse."},
                {"Hva skal jeg gjøre?", "Begynn ved HMS HQ. Se etter ting som virker malplassert, og kom tilbake når du har noe konkret."},
                {"Hvordan går etterforskningen?", "Jeg har full kontroll. Bortsett fra at jeg må telle de mistenkte en gang til."}
            };
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "Jeg har allerede analysert saken fra alle tenkelige vinkler. Faktisk har jeg en teori som forklarer nesten alt. Jeg mangler bare noen få detaljer.";
            topics = new String[][] {
                {"Hva er teorien din?", "Jeg vil ikke dele en uferdig analyse. Men jeg kan si at tidslinjen er viktigere enn folk tror."},
                {"Hva vet du om HMS?", "HMS hadde en tendens til å ville ha kontroll på alt. Det er relevant, men ikke nødvendigvis på den måten du tror."},
                {"Har du et alibi?", "Jeg kan dokumentere hva jeg gjorde. Spørsmålet er om du har tenkt å kontrollere det ordentlig."},
                {"Hva synes du om Proximozz?", "Han er etterforskningsleder. Det betyr ikke automatisk at han har forstått alle detaljene."}
            };
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Endelig noen som spør før de bestemmer seg for hvem som er skyldig. Jeg har observert en del, men du må stille de riktige spørsmålene.";
            topics = new String[][] {
                {"Hva har du observert?", "Jeg vil helst skille det jeg faktisk så, fra det andre har fortalt meg. Spør meg heller om konkrete tidspunkter og personer."},
                {"Hva tenker du om de andre?", "Alle virker litt for opptatt av å forklare seg. Det betyr ikke at alle skjuler det samme."},
                {"Har du snakket med HMS?", "Jeg har noen minner fra den siste tiden før hendelsen. Jeg vil ikke blande dem med rykter."},
                {"Kan du hjelpe meg videre?", "Sammenlign forklaringene. Hvis to personer beskriver samme hendelse forskjellig, undersøk hvorfor."}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Hvorfor ser alle på meg? Jeg har allerede forklart meg. Jeg fulgte med på det som skjedde, og jeg husker detaljene.";
            topics = new String[][] {
                {"Hvor var du den kvelden?", "Jeg har forklart hvor jeg var. Hvis du mener noe ikke stemmer, får du vise meg hvilket bevis du bygger det på."},
                {"Hvorfor er du så nervøs?", "Jeg er ikke nervøs. Jeg er lei av at folk bestemmer seg før de har undersøkt noe."},
                {"Hva vet du om HMS HQ?", "Jeg kjenner området. Det betyr ikke at jeg hadde noe med det som skjedde å gjøre."},
                {"Har du noe å skjule?", "Alle har ting de ikke ønsker å dele med hele serveren. Det gjør dem ikke automatisk skyldige."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "Dette er en bevart melding knyttet til HMS. Den inneholder ingen ferdig forklaring. Undersøk sporene rundt HMS HQ før du trekker konklusjoner.";
            topics = new String[][] {
                {"Spill av den siste meldingen", "Hvis du har kommet så langt, vet du at små detaljer kan bety mer enn de først ser ut til."},
                {"Hva bør jeg undersøke?", "Begynn med det som ikke passer inn. Et spor er bare nyttig når du forstår sammenhengen."},
                {"Avslutt", "Meldingen avsluttes."}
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

        addEvidenceTopic(dialogs, main, displayName, npcId, "vaktliste",
            "Jeg fant vaktlisten.", "Du har funnet en konkret endring i vaktlisten. Det er riktig å spørre hvem som ba om den, men ikke trekk en konklusjon før du har kontrollert den mot de andre tidspunktene.",
            "konfronter_vaktliste");
        addEvidenceTopic(dialogs, main, displayName, npcId, "hms_logg",
            "Jeg fant vedlikeholdsloggen.", "Loggen er interessant, men en signatur beviser ikke hvem som var til stede da notatet ble skrevet. Finn ut om klokkeslettet kan bekreftes av en uavhengig kilde.",
            "konfronter_logg");
        addEvidenceTopic(dialogs, main, displayName, npcId, "vitne_notat",
            "Jeg fant et håndskrevet notat.", "Det notatet bør behandles som en ledetråd, ikke som en fasit. Du må skille mellom det vitnet selv observerte og det noen fortalte videre.",
            "konfronter_notat");
        addEvidenceTopic(dialogs, main, displayName, npcId, "leveranse",
            "Jeg fant leveringskvitteringen.", "En levering kan vise at noe ble flyttet, men den beviser ikke hvem som tok imot pakken. Se etter en uavhengig bekreftelse.",
            "konfronter_leveranse");
        addEvidenceTopic(dialogs, main, displayName, npcId, "skisse",
            "Jeg fant skissen av HMS HQ.", "Skissen viser at noen kjente området godt. Men kunnskap om et sted er ikke bevis på skyld. Spør hva markeringen betyr.",
            "konfronter_skisse");
        addEvidenceTopic(dialogs, main, displayName, npcId, "analyse",
            "Jeg fant den uferdige analysen.", "To tidslinjer kan ikke begge være riktige hvis de bygger på samme klokke. Finn ut hvilken kilde som faktisk er pålitelig.",
            "konfronter_analyse");
        addEvidenceTopic(dialogs, main, displayName, npcId, "melding",
            "Jeg fant den avbrutte meldingen.", "Da bør du kontrollere klokkeslettene i stedet for å stole på hva folk husker. Spørsmålene må stilles på nytt med den nye opplysningen.",
            "konfronter_melding");
        addEvidenceTopic(dialogs, main, displayName, npcId, "inventar",
            "Jeg fant inventarlisten.", "En liste kan være feil, eller den kan være endret. Finn ut hvem som laget kopiene og om det finnes en eldre versjon.",
            "konfronter_inventar");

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

    private static String openingLine(String displayName) {
        String name = displayName.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        if (name.contains("proximozz")) {
            return "Jeg har full kontroll på situasjonen. Vi har tre mistenkte. Fire? Nettopp. Saken er mer alvorlig enn jeg trodde. Så – hva vil du vite?";
        }
        if (name.contains("nerdomega")) {
            return "Jeg har allerede analysert saken fra alle tenkelige vinkler. Faktisk har jeg en teori som forklarer nesten alt. Jeg skal bare finne de siste 47 detaljene.";
        }
        if (name.contains("lfpsas")) {
            return "Folk har det travelt med å bestemme seg for hvem som er skyldig. Kanskje de burde høre på hva folk faktisk sier først. Hva lurer du på?";
        }
        if (name.contains("xapham")) {
            return "Hvorfor ser alle på meg? Jeg har bare fulgt med på saken. Veldig nøye. Kanskje litt mer nøye enn nødvendig.";
        }
        if (name.contains("rockthatclock") || name.equals("hms")) {
            return "Du er her for å undersøke saken? Da bør du vite at ikke alt ved dette mysteriet er slik det ser ut. Se nøye på bevisene.";
        }
        return "Du kom for å snakke med meg? Jeg vet kanskje noe om det som har skjedd. Hva vil du spørre om?";
    }
}
