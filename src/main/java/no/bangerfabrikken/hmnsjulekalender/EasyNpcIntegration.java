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
import java.util.Map;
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
    private static final ResourceLocation UNASKED_INTERVIEW_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_not_asked_interview");
    private static final ResourceLocation CHAPTER_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "chapter_unlocked");
    private static final ResourceLocation PRESENTABLE_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_can_be_presented");
    private static final ResourceLocation PRESENTED_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_already_presented");
    private static final ResourceLocation COORDINATE_HINT_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_coordinates_available");
    private static final ResourceLocation RECORD_INTERVIEW_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_interview");
    private static final ResourceLocation RECORD_EVIDENCE_DELIVERY_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_evidence_delivery");
    private static final ResourceLocation SEND_CLUE_COORDINATES_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "send_clue_coordinates");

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
        ConditionRegistry.register(UNASKED_INTERVIEW_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && !MysterySavedData.get(player.serverLevel()).hasInterview(player, condition.customData()));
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
        ConditionRegistry.register(COORDINATE_HINT_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData() || !JulModeService.isActive(player)) return false;
            String evidenceId = condition.customData();
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return !data.hasEvidence(player, evidenceId)
                && data.evidencePlacement(evidenceId) != null
                && VirtualEvidenceService.isAvailableFor(player, evidenceId);
        });
        ActionRegistry.register(SEND_CLUE_COORDINATES_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.isEmpty() || !JulModeService.isActive(player)) return;
            String evidenceId = arguments.get(0);
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidenceId);
            if (data.hasEvidence(player, evidenceId)
                || placement == null
                || !VirtualEvidenceService.isAvailableFor(player, evidenceId)) {
                player.displayClientMessage(Component.literal(
                    "§7Det sporet er ikke tilgjengelig for deg akkurat nå."), false);
                return;
            }

            net.minecraft.core.BlockPos coordinates = placement.isBuried()
                ? placement.anchor() : placement.displayPosition();
            String title = EvidenceCatalog.get(evidenceId)
                .map(EvidenceCatalog.Evidence::title).orElse("sporet");
            String location = EvidenceCatalog.get(evidenceId)
                .map(EvidenceCatalog.Evidence::location).orElse("området");
            String searchNote = placement.isBuried()
                ? "§7Dette er søkesenteret. Hold spaden og undersøk tre ulike blokker i et område på omtrent 7×7 blokker rundt punktet."
                : "§7Se etter den virtuelle bokmarkøren ved koordinatene.";
            player.displayClientMessage(Component.literal(
                "§6§lKOORDINATER §8» §f" + title + " – " + location + "\n"
                    + "§eX: " + coordinates.getX() + "  Y: " + coordinates.getY()
                    + "  Z: " + coordinates.getZ() + "\n"
                    + "§7Dimensjon: " + placement.dimension() + "\n"
                    + searchNote), false);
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
                    "§6" + npcDisplayName(npcId) + " §8» §f" + evidenceReaction(npcId, evidenceId)),
                    false);
            }
            notifyChapterAdvance(player, previousChapter);
            VirtualEvidenceService.sync(player, true);
            if (firstPresentation) {
                notifyNextObjective(player);
            }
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
            || !data.hasEvidence(player, "hms_logg")
            || !data.hasEvidenceConnection(player, "vaktliste", "hms_logg")) return 1;
        if (!data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            || !data.hasEvidence(player, "analyse")
            || !data.hasEvidenceDelivery(player, "nerdomega", "analyse")
            || !data.hasEvidence(player, "vitne_notat")
            || !data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")) return 2;
        if (!data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
            || !data.hasEvidence(player, "inventar")
            || !data.hasEvidenceDelivery(player, "lfpsas", "inventar")
            || !data.hasEvidence(player, "skisse")
            || !data.hasEvidenceConnection(player, "inventar", "skisse")) return 3;
        if (!data.hasEvidenceDelivery(player, "xapham", "skisse")
            || !data.hasEvidence(player, "leveranse")
            || !data.hasEvidenceConnection(player, "skisse", "leveranse")
            || !data.hasEvidenceDelivery(player, "xapham", "leveranse")
            || !data.hasEvidence(player, "melding")
            || !data.hasEvidenceConnection(player, "hms_logg", "melding")) return 4;
        return 5;
    }

    /**
     * The accusation is unlocked only when the player has collected every clue and
     * presented the required documents to the people who can interpret them.
     */
    public static boolean isInvestigationComplete(ServerPlayer player) {
        if (player == null) return false;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        return data.hasInterview(player, "proximozz_topic_2")
            && data.hasEvidence(player, "vaktliste")
            && data.hasEvidenceDelivery(player, "proximozz", "vaktliste")
            && data.hasEvidence(player, "hms_logg")
            && data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            && data.hasEvidence(player, "analyse")
            && data.hasEvidenceDelivery(player, "nerdomega", "analyse")
            && data.hasEvidence(player, "vitne_notat")
            && data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
            && data.hasEvidence(player, "inventar")
            && data.hasEvidenceDelivery(player, "lfpsas", "inventar")
            && data.hasEvidence(player, "skisse")
            && data.hasEvidenceDelivery(player, "xapham", "skisse")
            && data.hasEvidence(player, "leveranse")
            && data.hasEvidenceDelivery(player, "xapham", "leveranse")
            && data.hasEvidence(player, "melding")
            && data.hasEvidenceDelivery(player, "hms", "melding")
            && data.hasEvidenceDelivery(player, "hms", "hms_logg")
            && data.hasEvidenceConnection(player, "vaktliste", "hms_logg")
            && data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")
            && data.hasEvidenceConnection(player, "inventar", "skisse")
            && data.hasEvidenceConnection(player, "skisse", "leveranse")
            && data.hasEvidenceConnection(player, "hms_logg", "melding");
    }

    /**
     * Gives placement-aware instructions without revealing coordinates. The administrator
     * chooses the anchor; players receive only the story location and the search mechanic.
     */
    private static String clueSearchObjective(ServerPlayer player, String evidenceId, String surfaceObjective) {
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidenceId);
        if (placement == null || !placement.isBuried()) return surfaceObjective;

        String location = EvidenceCatalog.get(evidenceId)
            .map(EvidenceCatalog.Evidence::location)
            .orElse("området");
        int searched = data.buriedSearchCount(player, evidenceId);
        return surfaceObjective + " §6Beviset er gjemt under bakken ved " + location
            + ". Hold en spade og høyreklikk på toppen av tre forskjellige jord-, sand-, grus- eller snøblokker "
            + "innen omtrent 7×7 blokker. Du skal undersøke bakken – ikke ødelegge terrenget. "
            + "§eSøkefremdrift: " + searched + "/" + VirtualEvidenceService.BURIED_SEARCH_BLOCKS_REQUIRED + " blokker.";
    }

    /** A single concrete next step for the player's own investigation. */
    public static String objectiveFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) {
            return "Start etterforskningen med /jul, og oppsøk Proxmiozz på politistasjonen.";
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasInterview(player, "proximozz_topic_2")) {
            return "Oppsøk Proxmiozz på politistasjonen og spør hvordan etterforskningen bør starte.";
        }
        if (!data.hasEvidence(player, "vaktliste")) {
            return clueSearchObjective(player, "vaktliste", "Let etter vaktlisten på politistasjonen. Den skal ligge i eller ved vaktkontoret.");
        }
        if (!data.hasEvidenceDelivery(player, "proximozz", "vaktliste")) {
            return "Gå tilbake til Proxmiozz og legg fram vaktlisten.";
        }
        if (!data.hasEvidence(player, "hms_logg")) {
            return clueSearchObjective(player, "hms_logg", "Undersøk HMS HQ og finn vedlikeholdsloggen.");
        }
        if (!data.hasEvidenceConnection(player, "vaktliste", "hms_logg")) {
            return "Les vaktlisten og vedlikeholdsloggen. Når begge er funnet, velg den riktige forklaringen i spørsmålet som dukker opp i chatten.";
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")) {
            return "Oppsøk NerdOmega utenfor fjøset og legg fram vedlikeholdsloggen.";
        }
        if (!data.hasEvidence(player, "analyse")) {
            return clueSearchObjective(player, "analyse", "Let etter NerdOmegas uferdige analyse på arbeidsbordet i låven.");
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "analyse")) {
            return "Legg den uferdige analysen fram for NerdOmega.";
        }
        if (!data.hasEvidence(player, "vitne_notat")) {
            return clueSearchObjective(player, "vitne_notat", "Søk etter det håndskrevne vitnenotatet mellom LFPSAS sitt hus og NerdOmegas bygg.");
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")) {
            return "Vurder hva vitnet faktisk så sammen med vedlikeholdsloggen. Velg den forklaringen som passer best når spørsmålet dukker opp i chatten.";
        }
        if (!data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")) {
            return "Oppsøk LFPSAS utenfor huset hennes og legg fram vitnenotatet.";
        }
        if (!data.hasEvidence(player, "inventar")) {
            return clueSearchObjective(player, "inventar", "Undersøk lager-/inventarområdet på HMS HQ og finn inventarlisten.");
        }
        if (!data.hasEvidenceDelivery(player, "lfpsas", "inventar")) {
            return "Vis inventarlisten til LFPSAS utenfor huset hennes.";
        }
        if (!data.hasEvidence(player, "skisse")) {
            return clueSearchObjective(player, "skisse", "Let etter Xaphams skisse av HMS HQ på planleggingsbordet i basen hans.");
        }
        if (!data.hasEvidenceConnection(player, "inventar", "skisse")) {
            return "Bruk inventarlisten og skissen til å vurdere hvordan noen kunne komme seg inn. Svar på spørsmålet i chatten.";
        }
        if (!data.hasEvidenceDelivery(player, "xapham", "skisse")) {
            return "Oppsøk Xapham utenfor basen hans og legg fram skissen.";
        }
        if (!data.hasEvidence(player, "leveranse")) {
            return clueSearchObjective(player, "leveranse", "Undersøk varemottaket ved HMS HQ og finn leveringskvitteringen.");
        }
        if (!data.hasEvidenceConnection(player, "skisse", "leveranse")) {
            return "Bruk kvitteringen og skissen til å rekonstruere hvor pakken kan ha blitt flyttet. Svar på spørsmålet i chatten.";
        }
        if (!data.hasEvidenceDelivery(player, "xapham", "leveranse")) {
            return "Vis leveringskvitteringen til Xapham og spør hvem som ba ham flytte pakken.";
        }
        if (!data.hasEvidence(player, "melding")) {
            return clueSearchObjective(player, "melding", "Gå tilbake til politistasjonen og let etter den avbrutte meldingen i arkivet.");
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "melding")) {
            return "Vurder advarselen i meldingen opp mot systemloggen. Svar på spørsmålet i chatten.";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "melding")) {
            return "Gå til fjerde etasje i HMS HQ og vis meldingen til RockThatClock.";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "hms_logg")) {
            return "Vis også vedlikeholdsloggen til RockThatClock i fjerde etasje.";
        }
        return isInvestigationComplete(player)
            ? "Etterforskningen er komplett. Les /jul sak og lever en begrunnet teori med /jul teori <navn> <begrunnelse>."
            : "Gå gjennom etterforskningsmappen med /jul bevis og saksoversikten med /jul sak.";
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

    /**
     * Tells the player the next concrete action after an evidence hand-in, even when
     * the hand-in does not itself advance the chapter number.
     */
    public static void notifyNextObjective(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return;
        player.displayClientMessage(Component.literal(
            "§6§lNESTE STEG §8» §f" + objectiveFor(player)
                + " §8(Bruk /jul status for å se dette igjen.)"),
            false);
    }

    public static void notifyChapterAdvance(ServerPlayer player, int previousChapter) {
        int currentChapter = chapterFor(player);
        if (currentChapter <= previousChapter) return;
        String message = switch (currentChapter) {
            case 2 -> "§aKAPITTEL 2 – DEN FJERDE ETASJEN §8» §fNerdOmega har sett den samme motsetningen i loggen. Han tror HMS forsøkte å varsle ham før han døde. Finn vedlikeholdsloggen og analysen hans. Nå skal dere finne ut om noen var i etasjen etter stengetid.";
            case 3 -> "§aKAPITTEL 3 – VITNET §8» §fTidslinjen har et hull. LFPSAS så lys og en skikkelse, men kunne ikke identifisere personen. Snakk med henne og finn ut hva hun faktisk kan bekrefte – ikke hva andre tror hun så.";
            case 4 -> "§aKAPITTEL 4 – DEN SKJULTE RUTEN §8» §fAdgangslisten kan ikke forklare hvordan noen kom seg inn. Inventarlisten har et usignert brikkenummer, og Xaphams skisse viser servicegangen. Nå må du undersøke om den forseglede pakken passer med den ruten.";
            case 5 -> "§aKAPITTEL 5 – DET SISTE VARSELET §8» §fPakken ble flyttet, og noen advarte om at klokkeslettene kunne være feil. RockThatClock kan forklare hva systemet faktisk registrerte. Ta med meldingen og vedlikeholdsloggen til fjerde etasje.";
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
        Map<Integer, String> coordinateHintTopics = Map.of();

        if (normalized.contains("proxmiozz")) {
            npcId = "proximozz";
            greeting = "HMS ble funnet død i fjerde etasje etter at juleforberedelsene var avsluttet. Dagen før hadde han bedt meg undersøke en leveranse som ikke stemte med registreringene. Han mente at noen hadde flyttet noe inn i bygget uten å føre det riktig. Nå er han død, vaktlisten er endret, og ingen kan forklare aktiviteten i etasjen. Vi må finne ut hva HMS oppdaget – og hvem som ville holde det skjult.";
            topics = new String[][] {
                {"Hva vet politiet om kvelden HMS døde?", "HMS ble funnet i fjerde etasje. Vi har ikke et sikkert dødstidspunkt, og vi har heller ikke en bekreftet gjerningsperson. Det vi vet, er at bygget skulle være stengt, men at papirene ikke forteller den samme historien. Jeg vil ikke arrestere noen på grunnlag av rykter."},
                {"Hva er det første som ikke stemmer?", "Kopien av vaktlisten sier at fjerde etasje skulle være tom. Men noen har skrevet om en adgangsperiode etter at kopien ble skrevet ut. Endringen mangler initialer. Finn kopien, så kan jeg legge den ved siden av originalen."},
                {"Hvordan begynner jeg etterforskningen?", "Finn vaktlisten her på politistasjonen og ta den med tilbake til meg. Når vi har kontrollert endringen, sender jeg deg til HMS HQ for å undersøke vedlikeholdsloggen. Den loggen kan fortelle oss om noen faktisk var i etasjen."},
                {"Hva synes du egentlig om NerdOmega?", "Han er irriterende smart, og han kan bruke en hel kveld på å diskutere en tidsangivelse. Men han ser detaljer andre overser. Bare ikke fortell ham at jeg sa det. Sist jeg ga ham et kompliment, førte han det inn i et regneark."},
                {"Hvor finner jeg vaktlisten?", "Den siste kopien ble lagt til side her på stasjonen før juleavslutningen. Jeg kan sende deg punktet, så slipper du å lete gjennom hvert eneste kontor. Velg koordinatspørsmålet, så får du stedet i chatten."}
            };
            coordinateHintTopics = Map.of(4, "vaktliste");
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "HMS ba meg undersøke hvorfor vedlikeholdsloggen viste aktivitet i fjerde etasje når vaktlisten sa at etasjen skulle være tom. Han nevnte også en pakke som var flyttet inn uten en tydelig mottaker. Jeg rakk aldri å gi ham svaret. Hvis vi finner ut når loggen ble skrevet, hvem som kunne komme inn og hvor pakken tok veien, kan vi kanskje forstå hva han hadde oppdaget.";
            topics = new String[][] {
                {"Hva ba HMS deg undersøke?", "Han mente at noen hadde tuklet med registreringene rundt juleforberedelsene. Han ba meg sammenligne vedlikeholdsloggen med vaktlisten. Da jeg gjorde det, fant jeg aktivitet i en etasje som skulle være tom. Jeg trodde først det var en ren systemfeil. Nå er jeg ikke så sikker."},
                {"Hvorfor er tidslinjen din delt i to?", "Fordi systemet kan lagre tidspunktet en oppføring blir skrevet inn, ikke tidspunktet arbeidet faktisk ble gjort. Den andre tidslinjen bygger på det noen så utenfor bygget. Vi mangler en uavhengig observasjon som kan fortelle hvilken rekkefølge som er mulig."},
                {"Hva trenger du fra vitnet?", "Jeg trenger at vi skiller mellom det vitnet faktisk så og det vi ønsker at vitnet skal ha sett. Lys i fjerde etasje er en observasjon. Et ansikt eller et navn er noe helt annet. Finn notatet, så må vi få LFPSAS til å bekrefte det."},
                {"Hva synes du om Proxmiozz?", "Han er som en levende arkivskuff med puls. Flytter du én rapport, merker han det før du rekker å si god jul. Men han er grundig, og akkurat nå er det en fordel. Jeg skal bare ikke si det til ham. Han kommer til å ramme det inn."},
                {"Hvor finner jeg vitnenotatet?", "Jeg husker at LFPSAS skrev det ned kort tid etter at hun så lyset i fjerde etasje. Notatet skal ligge i området mellom huset hennes og låven min. Jeg kan sende deg søkepunktet. Velg koordinatspørsmålet, så får du det i chatten."}
            };
            coordinateHintTopics = Map.of(4, "vitne_notat");
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Jeg har tenkt mye på den kvelden. Jeg så lys i fjerde etasje etter at HMS HQ skulle være tomt. Så så jeg noen ved servicegangen. Jeg kunne ikke se ansiktet, og jeg vil ikke at noen skal gjøre observasjonen min om til en anklage. Men det var ikke tilfeldig at jeg skrev det ned.";
            topics = new String[][] {
                {"Hva så du utenfor HMS HQ?", "Lyset i fjerde etasje var varmt og gyllent. Julestjerna i vinduet lyste fremdeles. Ved servicegangen så jeg en skikkelse som beveget seg mot trappen. Jeg så ikke ansiktet. Det var et kort øyeblikk, men jeg husker det fordi hele bygget skulle være tomt."},
                {"Hvorfor er tidspunktet i notatet usikkert?", "Det var et strømblink. Gangklokken stoppet eller gikk feil etterpå. Jeg skrev ned det klokken viste fordi jeg ville huske rekkefølgen, men jeg kan ikke love at tallet var riktig. Det jeg er sikker på, er lyset og skikkelsen."},
                {"Hva kan inventarlisten fortelle?", "Den kan fortelle om adgangsbrikkene ble levert tilbake slik de skulle. Hvis en brikke mangler signatur, betyr det at ingen kan bekrefte hvem som leverte den. Det er et hull i kontrollen – ikke bevis på hvem som tok den."},
                {"Hvorfor forteller du dette først nå?", "Fordi jeg ikke ville bli dratt inn i rykter. Jeg kjente flere av dem som hadde tilgang, og jeg vil ikke ødelegge livet til noen fordi jeg så en skygge. Nå som HMS er død, føles det verre å tie."}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Jeg vet at navnet mitt dukker opp i papirene om pakken. Jeg flyttet den fra varemottaket fordi noen sa den måtte opp før juleavslutningen. Men ingen skrev under som mottaker, og jeg åpnet den ikke. Nå er HMS død, og noen har tegnet en rød rute på skissen min. Jeg begynner å lure på om pakken var grunnen til at han undersøkte registreringene.";
            topics = new String[][] {
                {"Hvorfor tegnet du skissen av HMS HQ?", "Jeg tegnet grunnskissen for å vise rommene og adkomsten. Den røde ruten var ikke med da jeg tegnet den. Blyanten er min; den røde markeringen kom senere. Den går fra varemottaket og videre gjennom servicegangen."},
                {"Hvorfor flyttet du pakken?", "Jeg fikk beskjed om å flytte en forseglet pakke fra varemottaket. Det var juleforberedelser overalt, så jeg tenkte det var vanlig utstyr. Jeg satte den fra meg der jeg fikk beskjed om. Jeg åpnet den ikke, og jeg skrev ikke under som mottaker."},
                {"Hvem ba deg flytte den?", "Jeg vil gjerne gi deg et navn, men beskjeden kom ikke på en måte jeg kan dokumentere. Jeg husker at det ble sagt at pakken måtte opp før juleavslutningen. Kvitteringen og den røde ruta er det eneste jeg har som kan støtte forklaringen min."},
                {"Hvorfor brukte du servicegangen?", "Det er den raskeste veien når man bærer noe tungt. Man slipper å dra det gjennom hovedområdet. Men jeg brukte den fordi jeg fikk beskjed om å flytte pakken – ikke fordi jeg visste at noe ulovlig foregikk."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "HMS kom til meg fordi to forskjellige klokker ga to forskjellige svar. Han sa at leveransen og adgangsregistreringene ikke stemte, og at noen måtte kontrollere tidslinjen før juleavslutningen. Jeg forklarte hvordan systemet lagrer tidspunkt. Han ba meg se nærmere på en bestemt oppføring. Så ble han funnet død. Jeg vil vite om noen brukte tidsforvirringen til å skjule hvor de var.";
            topics = new String[][] {
                {"Hva er forskjellen på systemtid og gangklokken?", "Systemloggen registrerer når systemet lagrer en oppføring. Gangklokken viser den lokale tiden noen kunne lese av. Etter strømblinket var ikke de to nødvendigvis synkronisert. En tidslinje som blander dem, kan bli helt feil."},
                {"Hvem kunne ha kommet inn i fjerde etasje?", "Flere hadde grunn til å være i bygget. Vaktlisten viser hvem som skulle ha adgang, inventarlisten viser hva som skjedde med brikkene, og skissen viser en mulig alternativ rute. Først når du setter dem sammen, kan du vurdere hvem som faktisk hadde mulighet."},
                {"Hva forteller den avbrutte meldingen?", "Den forteller at noen visste at klokkeslettene kunne være misvisende. Men avsenderfeltet mangler. Det kan være en advarsel fra noen som ville hjelpe – eller et forsøk på å få etterforskningen til å se feil vei. Vi vet ikke ennå."},
                {"Hva var forholdet ditt til HMS?", "HMS var en del av dette miljøet lenge. Han kunne være krevende, og han likte å ha kontroll. Men han var også den som oppdaget når noe ikke stemte. Den siste samtalen vår handlet om en registrering han mente ikke burde finnes. Jeg skulle ønske jeg hadde spurt mer."}
            };
        } else {
            npcId = "vitne";
            greeting = "Jeg kan kanskje hjelpe, men vi må holde oss til det vi faktisk vet.";
            topics = new String[][] {
                {"Hva vet du?", "Vi må undersøke dokumentene og snakke med dem som var der."}
            };
        }

        DialogDataSet dialogs = new DialogDataSet();
        DialogDataEntry main = createDialogEntry("default", displayName, greeting);
        DialogDataEntry evidenceMenu = createDialogEntry(
            "jul_evidence", displayName, "Hvilket dokument vil du legge fram? Velg ett om gangen. Når du har spurt om noe, forsvinner spørsmålet fra listen.");

        main.setDialogButton(openDialogButton(
            "Jeg vil stille ett spørsmål", "jul_questions_1", null, null));
        main.setDialogButton(openDialogButton(
            "Jeg har et dokument eller et nytt spor", "jul_evidence", null, null));
        main.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));

        final int questionsPerPage = 4;
        int pageCount = (topics.length + questionsPerPage - 1) / questionsPerPage;
        for (int page = 0; page < pageCount; page++) {
            String pageLabel = "jul_questions_" + (page + 1);
            DialogDataEntry questionMenu = createDialogEntry(
                pageLabel, displayName, "Velg ett spørsmål. Du får svaret, og spørsmålet fjernes fra listen neste gang du åpner den.");

            int firstTopic = page * questionsPerPage;
            int lastTopic = Math.min(topics.length, firstTopic + questionsPerPage);
            for (int i = firstTopic; i < lastTopic; i++) {
                String answerLabel = "jul_topic_" + i;
                String interviewId = npcId + "_topic_" + i;
                String coordinateEvidenceId = coordinateHintTopics.get(i);
                DialogButtonEntry topicButton = coordinateEvidenceId == null
                    ? openDialogButton(topics[i][0], answerLabel, interviewId, null)
                    : openCoordinateHintDialogButton(
                        topics[i][0], answerLabel, interviewId, coordinateEvidenceId);
                questionMenu.setDialogButton(topicButton);

                DialogDataEntry answer = createDialogEntry(answerLabel, displayName, topics[i][1]);
                if (coordinateEvidenceId != null) {
                    addCoordinateRequestButton(answer, answerLabel, coordinateEvidenceId);
                }
                answer.setDialogButton(openDialogButton(
                    "Tilbake til spørsmålene", pageLabel, null, null));
                answer.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
                dialogs.addDialog(answer);
            }

            if (page + 1 < pageCount) {
                questionMenu.setDialogButton(openDialogButton(
                    "Flere spørsmål", "jul_questions_" + (page + 2), null, null));
            }
            if (page > 0) {
                questionMenu.setDialogButton(openDialogButton(
                    "Forrige spørsmålsside", "jul_questions_" + page, null, null));
            }
            questionMenu.setDialogButton(openDialogButton(
                "Tilbake til hovedmenyen", "default", null, null));
            dialogs.addDialog(questionMenu);
        }

        evidenceMenu.setDialogButton(openDialogButton(
            "Tilbake til hovedmenyen", "default", null, null));
        evidenceMenu.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));

        switch (npcId) {
            case "proximozz" -> addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vaktliste",
                "Jeg fant vaktlisten.", "Proxmiozz legger kopien ved siden av originalen. Han peker på endringen i adgangsperioden. «Dette er ikke en skrivefeil. Noen har endret kopien etter at den ble skrevet ut. Men det forteller oss ikke hvem som gjorde det. Nå må vi se om loggen viser at noen faktisk var i fjerde etasje.»",
                "konfronter_vaktliste");
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "NerdOmega leser linjen to ganger og slår opp i notatene sine. «Der er den. HMS hadde rett – noen registrerte aktivitet i fjerde etasje. Men dette er systemtiden, ikke nødvendigvis hendelsestiden. Jeg vil sette opp to mulige tidslinjer. Vi trenger et vitne før vi kan velge mellom dem.»",
                    "konfronter_logg");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "analyse",
                    "Jeg fant analysen din.", "NerdOmega skyver stolen bakover. «Jeg prøvde å få alt til å passe, men jeg mangler én brikke: noen som så noe uten å lese loggen først. LFPSAS skrev ned en observasjon. Finn notatet og få henne til å bekrefte hva hun faktisk så.»",
                    "konfronter_analyse");
            }
            case "lfpsas" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vitne_notat",
                    "Jeg fant vitnenotatet.", "LFPSAS kjenner igjen håndskriften. «Det er mitt. Jeg så lyset og en skikkelse ved servicegangen. Jeg så ikke ansiktet, og jeg vil ikke at noen skal late som jeg gjorde det. Men jeg er sikker på at fjerde etasje ikke var tom.»",
                    "konfronter_notat");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "inventar",
                    "Jeg fant inventarlisten.", "LFPSAS sammenligner numrene. «Denne brikken er ført tilbake uten signatur, og nummeret dukker opp igjen i kopien. Da kan ingen bevise hvem som hadde den. Det betyr at vi må undersøke om det fantes en annen vei inn.»",
                    "konfronter_inventar");
            }
            case "xapham" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "skisse",
                    "Jeg fant skissen.", "Xapham peker på den røde linjen. «Den der tegnet jeg ikke. Den er lagt til etterpå. Den viser at noen kunne gå fra varemottaket via servicegangen og opp mot fjerde etasje uten å bruke hovedinngangen. Men en rute på papir beviser ikke at den ble brukt.»",
                    "konfronter_skisse");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "Xapham blir stille et øyeblikk. «Det er pakken jeg flyttet. Jeg fikk beskjed om å sette den fra meg, men ingen skrev under som mottaker. Jeg åpnet den ikke. Nå skjønner jeg hvorfor den røde ruta bekymrer meg.»",
                    "konfronter_leveranse");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.", "RockThatClock leser meldingen og blir alvorlig. «Dette ble skrevet av noen som visste at tidslinjen ikke var til å stole på. Men avsenderen er borte. Vi må kontrollere den mot både gangklokken og systemloggen.»",
                    "konfronter_melding");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "RockThatClock peker på registreringsfeltet. «Dette klokkeslettet er når systemet lagret linjen. Ikke når noen nødvendigvis sto i rommet. HMS prøvde å få meg til å se den forskjellen før det var for sent.»",
                    "konfronter_logg");
            }
            default -> { }
        }

        dialogs.addDialog(evidenceMenu);
        dialogs.addDialog(main);
        return dialogs;
    }

    private static String evidenceReaction(String npcId, String evidenceId) {
        return switch (npcId + ":" + evidenceId) {
            case "proximozz:vaktliste" ->
                "Han legger kopien ved siden av originalen. «Dette er endret etter utskrift. Nå må vi finne ut om noen faktisk var i etasjen.»";
            case "nerdomega:hms_logg" ->
                "Han glemmer kaffekoppen. «Der er registreringen HMS ba meg se på. Vi må skille mellom når systemet skrev dette og når hendelsen skjedde.»";
            case "nerdomega:analyse" ->
                "Han blar raskt gjennom arkene. «Jeg har to mulige tidslinjer, men ingen uavhengig bekreftelse. Vi trenger det vitnet så jeg ikke bare gjetter.»";
            case "lfpsas:vitne_notat" ->
                "Hun kjenner igjen håndskriften. «Jeg skrev dette samme kveld. Jeg så en skikkelse, men ikke et ansikt. Ikke la noen gjøre observasjonen større enn den var.»";
            case "lfpsas:inventar" ->
                "Hun stopper ved det usignerte brikkenummeret. «Det er akkurat dette jeg var redd for. Vi kan ikke bevise hvem som leverte brikken tilbake.»";
            case "xapham:skisse" ->
                "Han peker på den røde streken. «Den er ikke min. Noen har lagt den inn etterpå – og den viser en vei jeg ikke hadde tenkt på.»";
            case "xapham:leveranse" ->
                "Han ser på kvitteringen. «Det er pakken jeg bar inn. Jeg vet hvem som ba meg flytte den, men jeg har ikke noe som beviser det. Jeg skulle ønske jeg hadde spurt.»";
            case "hms:melding" ->
                "Han leser den uten å si noe først. «Den advarselen er viktigere enn den ser ut. Noen prøvde å få oss til å kontrollere tiden.»";
            case "hms:hms_logg" ->
                "Han peker på tidsstempelet. «Dette er systemets tid. HMS prøvde å få meg til å forstå at noen blandet den med gangklokken.»";
            default -> "Han tar imot dokumentet og leser det nøye før han svarer.";
        };
    }

    private static DialogDataEntry createDialogEntry(String label, String displayName, String text) {
        DialogDataEntry dialog = new DialogDataEntry(label, displayName, "<dark_gray>" + text);
        dialog.setDialogOptions(new DialogOptionsData(
            true, true, true, null, null, null, DialogButtonConditionMode.HIDE));
        return dialog;
    }

    private static String nextStepAfterDelivery(String npcId, String evidenceId) {
        return switch (npcId + ":" + evidenceId) {
            case "proximozz:vaktliste" ->
                "Gå til HMS HQ og finn vedlikeholdsloggen. Ta den med til NerdOmega når du har funnet den.";
            case "nerdomega:hms_logg" ->
                "Finn NerdOmegas uferdige analyse på arbeidsbordet i låven, og legg den fram for ham.";
            case "nerdomega:analyse" ->
                "Finn det håndskrevne vitnenotatet mellom LFPSAS sitt hus og NerdOmegas bygg. Ta det med til LFPSAS.";
            case "lfpsas:vitne_notat" ->
                "Finn inventarlisten i lager-/inventarområdet på HMS HQ. Vis den til LFPSAS etterpå.";
            case "lfpsas:inventar" ->
                "Gå til Xapham sin base og finn skissen av HMS HQ på planleggingsbordet. Ta den med til Xapham.";
            case "xapham:skisse" ->
                "Finn leveringskvitteringen ved varemottaket på HMS HQ, og vis den til Xapham.";
            case "xapham:leveranse" ->
                "Gå tilbake til politistasjonen og finn den avbrutte meldingen i arkivet. Den skal vises til RockThatClock.";
            case "hms:melding" ->
                "Vis også vedlikeholdsloggen til RockThatClock i fjerde etasje på HMS HQ.";
            case "hms:hms_logg" ->
                "Etterforskningen er komplett. Bruk /jul sak for å gå gjennom sporene, og lever en begrunnet teori med /jul teori <navn> <begrunnelse>.";
            default ->
                "Bruk /jul status for å se neste oppgave i etterforskningen.";
        };
    }

    private static void addEvidenceTopic(
        DialogDataSet dialogs, DialogDataEntry evidenceMenu, String npcName, String npcId,
        String evidenceId, String question, String answerText, String interviewSuffix) {
        String label = "jul_evidence_" + evidenceId;
        String repeatLabel = "jul_evidence_repeat_" + evidenceId;

        String guidedAnswer = answerText + "\n\n<gold><bold>NESTE STEG</bold></gold>\n<dark_gray>"
            + nextStepAfterDelivery(npcId, evidenceId);
        DialogDataEntry answer = createDialogEntry(label, npcName, guidedAnswer);
        answer.setDialogButton(openDialogButton(
            "Tilbake til listen over funn og dokumenter", "jul_evidence", null, null));
        answer.setDialogButton(new DialogButtonEntry(
            "Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(answer);

        DialogDataEntry repeat = createDialogEntry(
            repeatLabel, npcName,
            "Vi har allerede lagt fram dette dokumentet. " + answerText
                + " Sammenlign dette med forklaringene fra de andre før du trekker en konklusjon."
                + "\n\nFor å se hva du bør gjøre videre nå, bruk /jul status.");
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
            "Legg fram dokument: " + question.replace("Jeg fant ", ""),
            "jul_present_" + evidenceId, actions);
        deliver = deliver.withConditions(Set.of(
            new ConditionDataEntry(PRESENTABLE_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(deliver);

        ActionDataSet repeatActions = new ActionDataSet();
        repeatActions.add(new ActionDataEntry(
            ActionDataType.OPEN_NAMED_DIALOG, repeatLabel));
        DialogButtonEntry revisit = new DialogButtonEntry(
            "Snakk videre om: " + question.replace("Jeg fant ", ""),
            "jul_repeat_" + evidenceId, repeatActions);
        revisit = revisit.withConditions(Set.of(
            new ConditionDataEntry(PRESENTED_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(revisit);
    }

    private static DialogButtonEntry openCoordinateHintDialogButton(
        String buttonText, String targetLabel, String interviewId, String evidenceId) {
        ActionDataSet actions = new ActionDataSet();
        if (interviewId != null) {
            actions.add(new ActionDataEntry(ActionDataType.CUSTOM, RECORD_INTERVIEW_ACTION + " " + interviewId));
        }
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        DialogButtonEntry button = new DialogButtonEntry(
            buttonText, targetLabel + "_button", actions);
        return button.withConditions(Set.of(
            new ConditionDataEntry(COORDINATE_HINT_CONDITION).withCustomData(evidenceId),
            new ConditionDataEntry(UNASKED_INTERVIEW_CONDITION).withCustomData(interviewId)));
    }

    private static void addCoordinateRequestButton(
        DialogDataEntry answer, String targetLabel, String evidenceId) {
        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM, SEND_CLUE_COORDINATES_ACTION + " " + evidenceId));
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        DialogButtonEntry button = new DialogButtonEntry(
            "Send meg koordinatene i chatten", "jul_coordinates_" + evidenceId, actions);
        answer.setDialogButton(button.withConditions(Set.of(
            new ConditionDataEntry(COORDINATE_HINT_CONDITION).withCustomData(evidenceId))));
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
        if (interviewId != null || requiredEvidence != null) {
            Set<ConditionDataEntry> conditions = new java.util.HashSet<>();
            if (interviewId != null) {
                conditions.add(new ConditionDataEntry(UNASKED_INTERVIEW_CONDITION).withCustomData(interviewId));
            }
            if (requiredEvidence != null) {
                conditions.add(new ConditionDataEntry(EVIDENCE_CONDITION).withCustomData(requiredEvidence));
            }
            button = button.withConditions(conditions);
        }
        return button;
    }

}
