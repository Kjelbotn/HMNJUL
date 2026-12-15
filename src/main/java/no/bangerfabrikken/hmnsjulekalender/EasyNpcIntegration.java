package no.bangerfabrikken.hmnsjulekalender;

import de.markusbordihn.easynpc.api.action.ActionRegistry;
import de.markusbordihn.easynpc.api.condition.ConditionRegistry;
import de.markusbordihn.easynpc.api.event.EasyNPCEventRegistry;
import de.markusbordihn.easynpc.api.event.EntityLifecycleListener;
import de.markusbordihn.easynpc.api.handler.EasyNPCAttributeHandler;
import de.markusbordihn.easynpc.api.pose.ModelPoseAPI;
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
import java.util.HashSet;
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
    public static final String PROP_TAG = "hmns_julekalender_prop";
    private static final ResourceLocation JUL_ACTIVE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "jul_active");
    private static final ResourceLocation EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_evidence");
    private static final ResourceLocation INTERVIEW_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_interview");
    private static final ResourceLocation UNASKED_INTERVIEW_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_not_asked_interview");
    private static final ResourceLocation CHOICE_AVAILABLE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "interrogation_choice_available");
    private static final ResourceLocation CHAPTER_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "chapter_unlocked");
    private static final ResourceLocation PRESENTABLE_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_can_be_presented");
    private static final ResourceLocation PRESENTED_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_already_presented");
    private static final ResourceLocation EVIDENCE_CONNECTION_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_connection_recorded");
    private static final ResourceLocation COORDINATE_HINT_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_coordinates_available");
    private static final ResourceLocation RECORD_INTERVIEW_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_interview");
    private static final ResourceLocation RECORD_EVIDENCE_DELIVERY_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_evidence_delivery");
    private static final ResourceLocation RECORD_INTERROGATION_CHOICE_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_interrogation_choice");
    private static final ResourceLocation SEND_CLUE_COORDINATES_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "send_clue_coordinates");
    private static final ResourceLocation START_SCENE_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "start_scene");
    private static final ResourceLocation SCENE_WAYPOINT_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "scene_waypoint_available");
    private static final ResourceLocation INVESTIGATION_COMPLETE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "investigation_complete");
    private static final ResourceLocation START_FINALE_CHAT_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "start_finale_chat");

    private EasyNpcIntegration() {}

    public static void register() {
        ConditionRegistry.register(INVESTIGATION_COMPLETE_CONDITION,
            (condition, player, npcContext) -> player != null && isInvestigationComplete(player));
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
        ConditionRegistry.register(CHOICE_AVAILABLE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            if (pair.length != 2) return false;
            String prefix = "choice_" + pair[0] + "_" + pair[1] + "_";
            return MysterySavedData.get(player.serverLevel()).interviewsFor(player).stream()
                .noneMatch(interview -> interview.startsWith(prefix));
        });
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
        ConditionRegistry.register(EVIDENCE_CONNECTION_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] parts = condition.customData().split(":", 4);
            if (parts.length != 4) return false;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return data.hasEvidenceDelivery(player, parts[0], parts[1])
                && data.hasEvidenceConnection(player, parts[2], parts[3]);
        });
        ConditionRegistry.register(COORDINATE_HINT_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData() || !JulModeService.isActive(player)) return false;
            String evidenceId = condition.customData();
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return !data.hasEvidence(player, evidenceId)
                && data.evidencePlacement(evidenceId) != null
                && VirtualEvidenceService.isAvailableFor(player, evidenceId);
        });
        ConditionRegistry.register(SCENE_WAYPOINT_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            MysterySavedData.SceneWaypoint waypoint = data.sceneWaypoint(condition.customData());
            String dimension = player.serverLevel().dimension().location().toString();
            boolean hasPath = NPCSceneService.hasPathForScene(data, condition.customData(), dimension);
            if ("proximozz_city".equals(condition.customData())) {
                List<MysterySavedData.ScenePathNode> cityPath = data.scenePath("proximozz_city");
                if (cityPath.size() < 4) return false;
                boolean allInOneDimension = cityPath.stream()
                    .allMatch(node -> node.dimension().equals(cityPath.get(0).dimension()));
                boolean shipStop = !cityPath.get(0).instruction().isBlank();
                boolean casinoStop = !cityPath.get(2).instruction().isBlank();
                return hasPath && allInOneDimension && shipStop && casinoStop;
            }
            return hasPath || (waypoint != null && waypoint.dimension().equals(dimension));
        });
        ActionRegistry.register(START_SCENE_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && !arguments.isEmpty()) {
                NPCSceneService.start(easyNPC.getEntity(), player, arguments.get(0));
            }
        });
        ActionRegistry.register(START_FINALE_CHAT_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null) MysteryChatSceneService.startFinale(player);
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
                ? "§7Dette er den nøyaktige dekkblokken. Grav den opp med en spade for å avdekke kisten."
                : "§7Se etter den midlertidige kisten ved koordinatene. Den vises bare i /jul.";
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
            // The Easy NPC dialogue already contains the full reaction. Avoid posting
            // the same paragraph a second time in chat when the evidence is presented.
            if ("lfpsas".equals(npcId) && MysteryService.isGardenQuestComplete(player)) {
                MysteryService.grantGardenReward(player);
            }
            notifyChapterAdvance(player, previousChapter);
            VirtualEvidenceService.sync(player, true);
            if (firstPresentation) {
                MysteryChatSceneService.startEvidenceReaction(player, npcId, evidenceId);
            }
            notifyDeductionReactions(player);
        });
        ActionRegistry.register(RECORD_INTERVIEW_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && !arguments.isEmpty()) {
                int previousChapter = chapterFor(player);
                MysterySavedData.get(player.serverLevel()).recordInterview(player, arguments.get(0));
                notifyChapterAdvance(player, previousChapter);
                VirtualEvidenceService.sync(player, true);
            }
        });
        ActionRegistry.register(RECORD_INTERROGATION_CHOICE_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.isEmpty()) return;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            if (data.recordInterview(player, arguments.get(0))) {
                player.displayClientMessage(Component.literal(
                    "§8[SAKSMAPPEN] §7Avhørsvalget er lagret i din personlige etterforskningsmappe."), false);
                notifyNextObjective(player);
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
                if (entity.getName().getString().trim().equalsIgnoreCase("HMS")) {
                    entity.addTag("hmns_jul_dead_hms");
                    if (entity instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(true);
                    ModelPoseAPI.setVanillaPose(easyNPC, net.minecraft.world.entity.Pose.SLEEPING);
                    entity.setSilent(true);
                    entity.setCustomNameVisible(true);
                }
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

    /** Binds selected Easy NPC models as silent scenery props visible only during /jul. */
    public static int bindProps(CommandSourceStack source, Collection<? extends Entity> targets) {
        if (!(source.getEntity() instanceof ServerPlayer)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        int bound = 0;
        int skipped = 0;
        for (Entity entity : targets) {
            if (entity instanceof EasyNPC<?> easyNPC) {
                entity.addTag(PROP_TAG);
                if (entity instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(true);
                entity.setSilent(true);
                entity.setCustomNameVisible(true);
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
                "§aKoblet " + configured + " Easy NPC-prop(er). De vises bare for spillere med aktiv /jul-modus, "
                    + "og har ingen samtale eller oppdragslogikk."), false);
        }
        if (ignored > 0 || configured == 0) {
            source.sendFailure(Component.literal("§e" + ignored + " valgte entitet(er) ble hoppet over. Velg Easy NPC-figurer."));
        }
        return configured;
    }

    /** Binds only the nearest Easy NPC, avoiding accidental selection of a nearby mob or item. */
    public static int bindNearest(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        net.minecraft.world.entity.Mob nearest = player.serverLevel().getEntitiesOfClass(
                net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(3.0D)).stream()
            .filter(entity -> entity instanceof EasyNPC<?>
                && npcKey(entity.getName().getString()) != null
                && !entity.getName().getString().trim().equalsIgnoreCase("HMS")
                && !entity.getTags().contains("hmns_jul_dead_hms"))
            .min(java.util.Comparator.comparingDouble(entity -> entity.distanceToSqr(player)))
            .orElse(null);
        if (nearest == null) {
            source.sendFailure(Component.literal("Fant ingen Easy NPC innen tre blokker. Stå nær NPC-en og prøv igjen."));
            return 0;
        }
        return bind(source, List.of(nearest));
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
            boolean sceneryCorpse = easyNPC.getEntity().getTags().contains("hmns_jul_dead_hms");
            boolean sceneryProp = easyNPC.getEntity().getTags().contains(PROP_TAG) || sceneryCorpse;
            if (sceneryProp) {
                // All scene props, including the HMS body, are strictly session-visible.
                conditions.removeIf(entry -> JUL_ACTIVE_CONDITION.equals(entry.customConditionId())
                    || CHAPTER_CONDITION.equals(entry.customConditionId()));
                conditions.add(new ConditionDataEntry(JUL_ACTIVE_CONDITION));
            } else {
                boolean alreadyAdded = conditions.stream()
                    .anyMatch(entry -> JUL_ACTIVE_CONDITION.equals(entry.customConditionId()));
                if (!alreadyAdded) conditions.add(new ConditionDataEntry(JUL_ACTIVE_CONDITION));
                String npcKey = npcKey(easyNPC.getEntity().getName().getString());
                if (npcKey != null && conditions.stream().noneMatch(entry ->
                    CHAPTER_CONDITION.equals(entry.customConditionId())
                        && entry.hasCustomData() && npcKey.equals(entry.customData()))) {
                    conditions.add(new ConditionDataEntry(CHAPTER_CONDITION).withCustomData(npcKey));
                }
            }
            displayData.setVisibilityConditionSet(new VisibilityConditionSet(conditions));
        }

        if (easyNPC.getEntity().getTags().contains("hmns_jul_dead_hms")
            || easyNPC.getEntity().getTags().contains(PROP_TAG)) {
            if (easyNPC.getEasyNPCDialogData() != null) {
                easyNPC.getEasyNPCDialogData().setDialogDataSet(new DialogDataSet());
            }
            return;
        }
        ensureOpeningDialog(easyNPC);
    }

    /**
     * Notifies the player once when a solved comparison becomes useful in a specific
     * NPC conversation. Notification state is separate from the response-unlock state.
     */
    public static void notifyDeductionReactions(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        notifyDeductionReaction(player, data, "proximozz", "missing_brick", "cell_report",
            "cell_report", "inventar", "Proxmiozz");
        notifyDeductionReaction(player, data, "nerdomega", "timestamp_pattern", "lab_samples",
            "lab_samples", "hms_logg", "NerdOmega");
        notifyDeductionReaction(player, data, "lfpsas", "witness_timing", "vitne_notat",
            "hms_logg", "vitne_notat", "LFPSAS");
        notifyDeductionReaction(player, data, "xapham", "route_and_package", "leveranse",
            "skisse", "leveranse", "Xapham");
    }

    private static void notifyDeductionReaction(
        ServerPlayer player,
        MysterySavedData data,
        String npcId,
        String reactionId,
        String presentedEvidence,
        String firstEvidence,
        String secondEvidence,
        String npcName) {
        if (!data.hasEvidenceDelivery(player, npcId, presentedEvidence)
            || !data.hasEvidenceConnection(player, firstEvidence, secondEvidence)) return;
        String notificationId = "deduction_reaction_notified_" + npcId + "_" + reactionId;
        if (data.hasInterview(player, notificationId)) return;
        data.recordInterview(player, notificationId);
        player.displayClientMessage(Component.literal(
            "§6§lNY SAMMENHENG §8» §fDu bør oppsøke " + npcName
                + ". Personen har noe å si etter at du koblet sporene sammen."), false);
    }

    /** All six story chapters are evidence-driven and can be completed in one session. */
    public static int chapterFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return 0;
        return storyChapterFor(player);
    }

    /** Six chapters weave the ten required clues into one continuous investigation. */
    private static int storyChapterFor(ServerPlayer player) {
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        if (!d.hasEvidence(player, "hms_logg") || !d.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            || !d.hasEvidence(player, "cell_report") || !d.hasEvidenceDelivery(player, "proximozz", "cell_report")) return 1;
        if (!d.hasEvidence(player, "vitne_notat") || !d.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")) return 2;
        if (!d.hasEvidence(player, "skisse") || !d.hasEvidenceDelivery(player, "xapham", "skisse")
            || !d.hasEvidence(player, "leveranse") || !d.hasEvidenceDelivery(player, "xapham", "leveranse")) return 3;
        if (!d.hasEvidence(player, "sjopiratskip_manifest")
            || !d.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")) return 4;
        if (!d.hasEvidence(player, "casino_regnskap")
            || !d.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
            || !d.hasEvidence(player, "clockwork_note")
            || !d.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")) return 5;
        return 6;
    }

    private static boolean hasChoice(ServerPlayer player, String branchId) {
        if (player == null) return false;
        String prefix = "choice_" + branchId + "_";
        return MysterySavedData.get(player.serverLevel()).interviewsFor(player).stream()
            .anyMatch(id -> id.startsWith(prefix));
    }

    /** Retained for compatibility; story chapters are no longer calendar-gated. */
    public static boolean waitingForNextEpisode(ServerPlayer player) {
        return false;
    }

    public static String episodeTitle(int episode) {
        return switch (episode) {
            case 1 -> "Et åsted som ikke stemmer";
            case 2 -> "Klagen som ble begravd";
            case 3 -> "Vitnet i snøen";
            case 4 -> "Pakken ingen ville eie";
            case 5 -> "Pengene og rakettene";
            case 6 -> "Klokken og den gamle nøkkelen";
            default -> "Den siste forklaringen";
        };
    }

    private static String episodeCliffhanger(int episode) {
        return switch (episode) {
            case 1 -> "HMS-loggen viser aktivitet i fjerde etasje. En klage ble lukket uten signert kontroll.";
            case 2 -> "LFPSAS så lys ved servicegangen, men hun så ikke ansiktet. Xapham kjenner ruten.";
            case 3 -> "En forseglet pakke på 17,4 kilo ble flyttet uten vanlig mottakskontroll.";
            case 4 -> "Manifestet og regnskapet viser en skjult forsendelse. R.K. er fremdeles bare en kode.";
            case 5 -> "En mekanisme kunne stoppe veggklokken. Den gamle operatørnøkkelen peker mot en ny identitet.";
            case 6 -> "RockThatClock forsvarer HMS. Nå må spilleren legge fram tidslinjen og kreve et svar.";
            default -> "Den siste forklaringen venter.";
        };
    }

    /**
     * The accusation is unlocked only when the player has collected every clue and
     * presented the required documents to the people who can interpret them.
     */
    public static boolean isInvestigationComplete(ServerPlayer player) {
        if (player == null) return false;
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        return d.hasEvidence(player, "hms_logg") && d.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            && d.hasEvidence(player, "cell_report") && d.hasEvidenceDelivery(player, "proximozz", "cell_report")
            && d.hasEvidence(player, "vitne_notat") && d.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
            && d.hasEvidence(player, "skisse") && d.hasEvidenceDelivery(player, "xapham", "skisse")
            && d.hasEvidence(player, "leveranse") && d.hasEvidenceDelivery(player, "xapham", "leveranse")
            && d.hasEvidence(player, "sjopiratskip_manifest") && d.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")
            && d.hasEvidence(player, "casino_regnskap") && d.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
            && d.hasEvidence(player, "clockwork_note") && d.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")
            && d.hasEvidence(player, "operator_ledger") && d.hasEvidenceDelivery(player, "hms", "operator_ledger")
            && d.hasEvidence(player, "melding") && d.hasEvidenceDelivery(player, "hms", "melding")
            && d.hasEvidenceConnection(player, "hms_logg", "vitne_notat")
            && d.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest")
            && d.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap")
            && d.hasEvidenceConnection(player, "hms_logg", "clockwork_note")
            && d.hasEvidenceConnection(player, "clockwork_note", "operator_ledger");
    }

    /**
     * Gives placement-aware instructions without revealing coordinates. The administrator
     * chooses the anchor; players receive only the story location and the search mechanic.
     */
    private static String clueSearchObjective(ServerPlayer player, String evidenceId, String surfaceObjective) {
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidenceId);
        if (placement == null) return surfaceObjective;
        if (!placement.isBuried()) {
            return surfaceObjective + " §6Når du er nær riktig punkt, vises en midlertidig kiste over funnstedet. "
                + "Den er bare synlig i /jul. Høyreklikk kisten for å hente dokumentet.";
        }
        String location = EvidenceCatalog.get(evidenceId)
            .map(EvidenceCatalog.Evidence::location).orElse("området");
        return surfaceObjective + " §6Beviset er gravd ned ved " + location
            + ". Finn dekkblokken og grav akkurat denne blokken opp med spade. "
            + "En kiste vises i hullet bare for deg. Høyreklikk den for å hente dokumentet.";
    }

    /** A single concrete next step for the player's own investigation. */
    public static String objectiveFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player))
            return "Start etterforskningen med /jul, og oppsøk Proxmiozz på politistasjonen.";
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        if (!d.hasEvidence(player, "hms_logg")) return clueSearchObjective(player, "hms_logg",
            "Start på åstedet i fjerde etasje på HMS HQ. Finn vedlikeholdsloggen ved skrivebordet.");
        if (!d.hasEvidenceDelivery(player, "nerdomega", "hms_logg"))
            return "Ta vedlikeholdsloggen til NerdOmega. Be ham skille systemtid fra faktisk hendelsestid.";
        if (!d.hasEvidence(player, "cell_report")) return clueSearchObjective(player, "cell_report",
            "Undersøk celle to på politistasjonen. Finn klagen som ble lukket uten signert kontroll.");
        if (!d.hasEvidenceDelivery(player, "proximozz", "cell_report"))
            return "Legg klagen fram for Proxmiozz. Press ham på hvorfor han lukket saken etter muntlig beskjed.";
        if (!d.hasEvidence(player, "vitne_notat")) return clueSearchObjective(player, "vitne_notat",
            "Oppsøk snøstien ved huset til LFPSAS. Finn vitnenotatet hun skrev samme kveld.");
        if (!d.hasEvidenceDelivery(player, "lfpsas", "vitne_notat"))
            return "Vis vitnenotatet til LFPSAS. La henne bekrefte hva hun så – og hva hun ikke kunne se.";
        if (!d.hasEvidenceConnection(player, "hms_logg", "vitne_notat"))
            return "Sammenlign loggen og vitnenotatet. Du har et tidsrom, ikke et sikkert klokkeslett eller ansikt.";
        if (!d.hasEvidence(player, "skisse")) return clueSearchObjective(player, "skisse",
            "Gå til Xaphams base. Finn originalskissen av HMS HQ med den senere røde ruten.");
        if (!d.hasEvidenceDelivery(player, "xapham", "skisse"))
            return "Vis skissen til Xapham. Be ham kontrollere originalen og forklare servicegangen.";
        if (!d.hasEvidence(player, "leveranse")) return clueSearchObjective(player, "leveranse",
            "Undersøk varemottaket på HMS HQ. Finn kvitteringen for den forseglede pakken på 17,4 kilo.");
        if (!d.hasEvidenceDelivery(player, "xapham", "leveranse"))
            return "Legg kvitteringen fram for Xapham. Be ham fortelle hvorfor han flyttet pakken.";
        if (!d.hasEvidence(player, "sjopiratskip_manifest")) return clueSearchObjective(player, "sjopiratskip_manifest",
            "Undersøk lasterommet på sjørøverskipet. Manifestet ligger bak en løs planke.");
        if (!d.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest"))
            return "Ta manifestet til Proxmiozz. Be ham sammenligne vekt og emballasje med kvitteringen.";
        if (!d.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest"))
            return "Sammenlign vekten og den blå tauenden på kvitteringen med manifestet. Er det samme forsendelse?";
        if (!d.hasEvidence(player, "casino_regnskap")) return clueSearchObjective(player, "casino_regnskap",
            "Finn den løse regnskapssiden i casinoets bakrom. Se etter NORDLYS-17.");
        if (!d.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap"))
            return "Ta regnskapssiden til NerdOmega. Be ham skille dokumentert betaling fra teorien om R.K.";
        if (!d.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap"))
            return "Koble manifestet til regnskapet. Betalingen viser tildekking, men R.K. er ikke et sikkert navn.";
        if (!d.hasEvidence(player, "clockwork_note")) return clueSearchObjective(player, "clockwork_note",
            "Gå ned i kjelleren på HMS HQ. Undersøk veggklokken og kalibreringslappen bak mekanismen.");
        if (!d.hasEvidenceDelivery(player, "nerdomega", "clockwork_note"))
            return "Vis kalibreringslappen til NerdOmega. Be ham sammenligne tre-strek-merket med loggen.";
        if (!d.hasEvidenceConnection(player, "hms_logg", "clockwork_note"))
            return "Koble vedlikeholdsloggen til kalibreringslappen. Hvordan kunne veggklokken vise feil tid?";
        if (!d.hasEvidence(player, "operator_ledger")) return clueSearchObjective(player, "operator_ledger",
            "Finn operatørprotokollen i det tekniske rommet på HMS HQ.");
        if (!d.hasEvidenceDelivery(player, "hms", "operator_ledger"))
            return "Konfronter RockThatClock med nøkkel 04-17 og profiloverføringen. Han skal fortsatt ikke tilstå.";
        if (!d.hasEvidenceConnection(player, "clockwork_note", "operator_ledger"))
            return "Sammenlign R.K.-merket med nøkkelprotokollen og navnefragmentet. Hva peker dette mot – og hva beviser det ikke?";
        if (!d.hasEvidence(player, "melding")) return clueSearchObjective(player, "melding",
            "Finn den avbrutte meldingen i arkivskapet på politistasjonen.");
        if (!d.hasEvidenceDelivery(player, "hms", "melding"))
            return "Ta den avbrutte meldingen til RockThatClock. Be ham forklare hvorfor tidslinjen ble trukket i tvil.";
        return isInvestigationComplete(player)
            ? "Saksbevisene er komplette. Åpne /jul sak, sett sammen tidslinjen og konfronter RockThatClock i finalen."
            : "Åpne /jul sak og kontroller hvilke koblinger som mangler.";
    }

    /** Returns the optional interrogation outcomes recorded by this player's own case file. */
    public static List<String> interrogationChoiceNotes(ServerPlayer player) {
        if (player == null) return List.of();
        Set<String> interviews = MysterySavedData.get(player.serverLevel()).interviewsFor(player);
        List<String> notes = new ArrayList<>();
        addChoiceNote(notes, interviews, "choice_proximozz_accountability_a",
            "Proxmiozz: Du konfronterte ham med at han lot HMS sine inspeksjoner fortsette.");
        addChoiceNote(notes, interviews, "choice_proximozz_accountability_b",
            "Proxmiozz: Du ba ham forklare rakettoppskytningen mot HMS sin base.");
        addChoiceNote(notes, interviews, "choice_nerdomega_method_a",
            "NerdOmega: Du krevde rådata og ba ham skille registrering fra teori.");
        addChoiceNote(notes, interviews, "choice_nerdomega_method_b",
            "NerdOmega: Du fikk se den skjulte backupkopien.");
        addChoiceNote(notes, interviews, "choice_lfpsas_trust_a",
            "LFPSAS: Du bygget tillit, og hun fortalte om metallporten ved servicegangen.");
        addChoiceNote(notes, interviews, "choice_lfpsas_trust_b",
            "LFPSAS: Du spurte hvorfor hun ventet med å fortelle om observasjonen.");
        addChoiceNote(notes, interviews, "choice_xapham_audit_a",
            "Xapham: Du krevde originalfila og versjonshistorikken.");
        addChoiceNote(notes, interviews, "choice_xapham_audit_b",
            "Xapham: Du konfronterte ham med at han flyttet pakken uten signert kvittering.");
        addChoiceNote(notes, interviews, "choice_hms_defence_a",
            "RockThatClock: Du konfronterte ham med motsetningene i loggene.");
        addChoiceNote(notes, interviews, "choice_hms_defence_b",
            "RockThatClock: Du lot ham forklare hvorfor inspeksjonene gikk så langt.");
        addChoiceNote(notes, interviews, "choice_hms_operator_a",
            "RockThatClock: Du ba ham forklare hvorfor den gamle operatørnøkkelen ikke var sperret.");
        addChoiceNote(notes, interviews, "choice_hms_operator_b",
            "RockThatClock: Du konfronterte ham med navnefragmentet i den gamle protokollen.");
        return List.copyOf(notes);
    }

    private static void addChoiceNote(List<String> notes, Set<String> interviews, String id, String note) {
        if (interviews.contains(id)) notes.add(note);
    }

    /** Returns the names of required story NPCs that have been explicitly bound in loaded worlds. */
    public static Set<String> boundStoryNpcNames(Iterable<net.minecraft.server.level.ServerLevel> levels) {
        Set<String> found = new HashSet<>();
        for (net.minecraft.server.level.ServerLevel level : levels) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof EasyNPC<?>) || !entity.getTags().contains(NPC_TAG)
                    || entity.getTags().contains("hmns_jul_dead_hms")) continue;
                String key = npcKey(entity.getName().getString());
                if (key != null) found.add(key);
            }
        }
        return Set.copyOf(found);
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
        // chapterFor() returns the chapter whose requirements are still in progress.
        // NPCs must therefore unlock at the START of the chapter that needs them,
        // not after that chapter has already been completed.
        return switch (npcId) {
            case "proximozz", "nerdomega" -> chapter >= 1;
            case "lfpsas" -> chapter >= 2;
            case "xapham" -> chapter >= 3;
            case "hms" -> chapter >= 6;
            default -> true;
        };
    }

    /**
     * Returns the next uncollected main clue that the player is currently allowed to find.
     * The explicit order mirrors objectiveFor() and avoids alphabetical clue ordering.
     */
    public static String nextEvidenceIdFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return null;
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        for (String id : List.of("hms_logg", "cell_report", "vitne_notat", "skisse",
            "leveranse", "sjopiratskip_manifest", "casino_regnskap", "clockwork_note",
            "operator_ledger", "melding")) {
            if (!d.hasEvidence(player, id) && VirtualEvidenceService.isAvailableFor(player, id)) return id;
        }
        return null;
    }

    /**
     * Tells the player the next concrete action after an evidence hand-in, even when
     * the hand-in does not itself advance the chapter number.
     */
    /** Posts a short, persistent reminder. Full instructions stay in /jul luke. */
    public static void notifyNextObjective(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return;
        player.displayClientMessage(Component.literal(
            "§6JULEMYSTERIET §8» §fNeste oppgave: §e/jul luke §8| §fSøkepunkt: §e/jul koordinater"),
            false);
    }

    /** Chapter changes are announced in one short line; detailed guidance is on demand. */
    public static void notifyChapterAdvance(ServerPlayer player, int previousChapter) {
        int currentChapter = chapterFor(player);
        if (currentChapter <= previousChapter) return;
        player.displayClientMessage(Component.literal(
            "§aNytt kapittel: §f" + episodeTitle(currentChapter)
                + " §8| §7Skriv /jul luke for neste oppgave."),
            false);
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
            greeting = "Sett deg. Jeg skal spare deg for politisjargongen: HMS er død, og jeg har ikke gjort jobben min godt nok. Jeg lot klager forsvinne fordi det var enklere enn å utfordre ham. Og ja, jeg sendte raketter mot basen hans. Det var idiotisk. Men nå skal vi holde oss til det vi kan dokumentere.";
            topics = new String[][] {
                {"Hvorfor ble klagen fra celle to lukket?", "Fordi jeg godtok en muntlig beskjed i stedet for å kreve en signert vurdering. Klagen beskrev en inspeksjon uten dokumentert grunnlag. Jeg visste at HMS gikk for langt, men lot saken dø. Det var korrupsjon forkledd som effektiv saksbehandling."},
                {"Hva skjedde med rakettene?", "Jeg skjøt dem mot ytterveggen på HMS HQ etter en av inspeksjonene. Jeg ville skremme ham og markere at folk var lei. Jeg rapporterte det ikke, og jeg ryddet opp etterpå. Det er mitt ansvar. Men rakettene beviser ikke at jeg var i fjerde etasje da HMS døde."},
                {"Hva vet du om nøkkel 04-17?", "Jeg har sett nummeret i den gamle adgangssaken. Returen ble registrert uten signatur. Jeg lot det passere. Det betyr at vi ikke kan stole på at nøkkelen faktisk var levert tilbake – men det forteller oss ikke hvem som bar den."}
            };
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "Lukk døra. HMS er død, men ikke lat som om det gjør alt han gjorde greit. Han brukte adminrettighetene som et våpen. Jeg har dokumentasjon på det. Jeg har også teorier som kan være fullstendig på trynet. Så vi gjør dette ordentlig: fakta først, mistanker etterpå. Og ja, jeg banner når jeg blir forbanna.";
            topics = new String[][] {
                {"Hva er fakta, og hva er teoriene dine?", "Fakta er det som står i kilder vi kan kontrollere: klagen min, registreringene i loggen, pakken og betalingene. Teorien min er hvem som sto bak. Jeg har tatt feil før. Ikke la meg – eller noen andre – hoppe fra et spor til en dom."},
                {"Hvorfor stolte du ikke på HMS?", "Fordi han teleporterte meg inn til inspeksjoner, åpnet kistene mine og gikk gjennom inventaret uten å vise til et konkret regelbrudd. Jeg klaget. Saken forsvant. Det var ikke paranoia. Men det betyr ikke at alle mistankene mine om hvem som sto bak, er riktige."},
                {"Hva betyr NORDLYS-17?", "Det går igjen i loggen, manifestet og regnskapet. Det er en dokumentert forbindelse mellom transporten og betalingen. R.K. står i regnskapet, men det er en kode – ikke et navn. Vi trenger nøkkelprotokollen før vi peker på noen."}
            };
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Hei. Kom inn, men pass på isen ved trappa. Jeg vil gjerne hjelpe, men jeg vil ikke at noen skal bli beskyldt for noe jeg ikke faktisk så. Jeg skrev ned det jeg husket samme kveld. Det er ikke alt, og jeg kan ikke fylle inn hullene med gjetting.";
            topics = new String[][] {
                {"Hva så du den kvelden?", "Jeg så et varmt lys i fjerde etasje og en skikkelse ved servicegangen. Den sto helt stille da lyset blinket. Jeg kunne ikke se ansiktet, og jeg vet ikke om det var en person eller en figur. Jeg vil ikke at notatet mitt skal brukes til å late som jeg identifiserte noen."},
                {"Hvor sikker er du på tidspunktet?", "Ikke særlig. Gangklokken viste noe som ikke stemte etter et strømblink. Jeg husker lyset og lyden av metall mot metall bedre enn klokkeslettet. Jeg skrev ned det jeg så, ikke en fasit på når det skjedde."}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Jeg vil gjerne hjelpe, men vi må skille mellom hva jeg gjorde og hva jeg visste. Jeg flyttet en forseglet pakke etter en intern beskjed. Jeg åpnet den ikke, og jeg visste ikke hva den inneholdt. Jeg burde ha krevd en signert bestilling. Det gjorde jeg ikke.";
            topics = new String[][] {
                {"Hvorfor flyttet du pakken?", "Beskjeden så ut til å komme fra en intern konto jeg stolte på. Jeg flyttet pakken fra varemottaket og satte den fra meg der instruksen sa. Jeg åpnet den aldri. Det var uansvarlig å ikke kontrollere avsenderen, men jeg visste ikke hva jeg fraktet."},
                {"Hvem endret skissen?", "Den røde ruta er ikke i originalfila. Jeg kan vise forskjellen mellom versjonene, men filhistorikken identifiserer ikke sikkert personen som gjorde endringen. Skissen viser en mulig rute – ikke et ansikt."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "Du har funnet flere spor enn jeg hadde ventet. Men ikke forveksle tilgang med skyld. HMS sine inspeksjoner var nødvendige for å holde orden, selv om enkelte mislikte dem. Legg fram det du har. Jeg svarer på det som kan dokumenteres.";
            topics = new String[][] {
                {"Hvorfor forsvarer du HMS sine inspeksjoner?", "Fordi serveren trengte kontroll. Folk liker å kalle det maktmisbruk når noen undersøker dem. HMS kunne være hard, men han mente at reglene måtte håndheves. Jeg mener fortsatt at serveren trengte den styringen."},
                {"Hva vet du om nøkkel 04-17?", "Gamle nøkler og profiler ble flyttet under systemendringer. En nøkkel kan overleve en profil. Det betyr ikke at den samme personen brukte den. Du bør være sikker på hva protokollen faktisk viser før du trekker konklusjoner."}
            };
        } else {
            npcId = "vitne";
            greeting = "Vi må holde oss til det vi faktisk vet. Undersøk dokumentene og snakk med dem som var der.";
            topics = new String[][] {{"Hva vet du?", "Vi må undersøke dokumentene og snakke med dem som var der."}};
        }

        String sceneId = switch (npcId) {
            case "proximozz" -> "proxmiozz_office";
            case "nerdomega" -> "nerdomega_bunker";
            case "lfpsas" -> "lfpsas_garden";
            case "xapham" -> "xapham_serverroom";
            case "hms" -> "rockthatclock_fourth_floor";
            default -> null;
        };
        String openingText = greeting;
        DialogDataSet dialogs = new DialogDataSet();
        DialogDataEntry main = createDialogEntry("default", displayName, openingText);
        DialogDataEntry evidenceMenu = createDialogEntry(
            "jul_evidence", displayName,
            "Hvilket av hoveddokumentene vil du legge fram? Hver levering registreres i din egen saksmappe.");

        main.setDialogButton(openDialogButton(
            "Jeg vil stille et spørsmål", "jul_questions_1", null, null));
        main.setDialogButton(openDialogButton(
            "Jeg har et dokument eller et nytt spor", "jul_evidence", null, null));

        if (sceneId != null) {
            ActionDataSet followActions = new ActionDataSet();
            followActions.add(new ActionDataEntry(ActionDataType.CUSTOM, START_SCENE_ACTION + " " + sceneId));
            followActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
            DialogButtonEntry followButton = new DialogButtonEntry(
                "Følg meg langs den oppsatte ruten", "jul_follow_scene_" + sceneId, followActions);
            followButton = followButton.withConditions(Set.of(
                new ConditionDataEntry(SCENE_WAYPOINT_CONDITION).withCustomData(sceneId)));
            main.setDialogButton(followButton);
        }
        main.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        evidenceMenu.setDialogButton(openDialogButton("Tilbake til hovedmenyen", "default", null, null));
        evidenceMenu.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));

        switch (npcId) {
            case "proximozz" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "cell_report",
                    "Jeg fant klagen fra celle to.",
                    "Proxmiozz leser dokumentet og mister det selvsikre uttrykket. «Jeg lukket saken etter muntlig beskjed. Ingen signerte returen av 04-17. Det var ikke godt politiarbeid. Jeg lot HMS slippe unna fordi det var enklere.»",
                    "cell_report");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "sjopiratskip_manifest",
                    "Jeg fant manifestet fra sjørøverskipet.",
                    "«17,4 kilo og den blå tauenden. Det passer med kvitteringen. Jeg kan ikke forklare hvem som bestilte lasten. Ta regnskapet til NerdOmega – men ikke gjør R.K. om til et navn ennå.»",
                    "sjopiratskip_manifest");
            }
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.",
                    "NerdOmega leser linjene. «Der er NORDLYS-17 og den administrative overføringen. Loggen viser registrert aktivitet, ikke et ansikt. Vi trenger uavhengige kilder før vi bestemmer hva som skjedde.»",
                    "hms_logg");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "casino_regnskap",
                    "Jeg fant regnskapssiden fra casinoet.",
                    "«To delbetalinger, samme referanse. Det knytter pengene til transporten. R.K. kan være en kode. Jeg nekter å late som initialer er en tilståelse.»",
                    "casino_regnskap");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "clockwork_note",
                    "Jeg fant kalibreringslappen bak veggklokken.",
                    "«Kretsen kunne stoppe veggklokken mens serverloggen fortsatte. Det forklarer hvordan tidsbildet kunne manipuleres. Men hvem som gjorde det, må vi finne i de andre sporene.»",
                    "clockwork_note");
            }
            case "lfpsas" -> addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vitne_notat",
                "Jeg fant vitnenotatet ditt.",
                "LFPSAS kjenner igjen håndskriften. «Det er mitt. Jeg så lyset og en skikkelse, men ikke ansiktet. Ikke skriv at jeg identifiserte noen. Jeg vil bare at dere skal finne ut hva som faktisk skjedde.»",
                "vitne_notat");
            case "xapham" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "skisse",
                    "Jeg fant skissen av servicegangen.",
                    "Xapham sammenligner linjene. «Den røde ruta ble lagt til etter at jeg lagret originalen. Den viser en mulig rute, men ikke hvem som gikk der.»",
                    "skisse");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.",
                    "«Det er pakken jeg flyttet. Vekten er 17,4 kilo. Jeg åpnet den ikke, og jeg visste ikke hva den inneholdt. Jeg burde ha krevd en signatur.»",
                    "leveranse");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "operator_ledger",
                    "Jeg fant operatørprotokollen.",
                    "RockThatClock studerer nøkkelnummeret. «04-17 har vært gjennom flere systemendringer. En gammel nøkkel kan dukke opp i en ny protokoll uten at det betyr at en person har skiftet identitet.» Han lukker boka litt for raskt.",
                    "operator_ledger");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.",
                    "Han leser den i stillhet. «En advarsel er ikke et bevis på hvem som gjorde noe. Men jeg forstår hvorfor du vil kontrollere tidslinjen.»",
                    "melding");
            }
            default -> { }
        }

        final int questionsPerPage = 4;
        DialogDataEntry questionMenu = createDialogEntry(
            "jul_questions_1", displayName, "Velg et spørsmål. Du kan lese svaret på nytt senere.");
        for (int i = 0; i < topics.length; i++) {
            String answerLabel = "jul_topic_" + i;
            String interviewId = npcId + "_topic_" + i;
            questionMenu.setDialogButton(openDialogButton(topics[i][0], answerLabel, interviewId, null));
            DialogDataEntry replay = createDialogEntry(answerLabel, displayName, topics[i][1]);
            replay.setDialogButton(openDialogButton("Tilbake til spørsmålene", "jul_questions_1", null, null));
            replay.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
            dialogs.addDialog(replay);
        }
        questionMenu.setDialogButton(openDialogButton("Tilbake til hovedmenyen", "default", null, null));
        questionMenu.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(questionMenu);
        dialogs.addDialog(evidenceMenu);
        dialogs.addDialog(main);
        return dialogs;
    }

    private static String evidenceReaction(String npcId, String evidenceId) {
        return switch (npcId + ":" + evidenceId) {
            case "proximozz:vaktliste" ->
                "Han legger kopien ved siden av originalen og blir stille. «Den er endret etter utskrift. HMS krevde at alle andre fulgte reglene, men hans egne spor var tydeligvis ikke like ryddige.»";
            case "nerdomega:hms_logg" ->
                "Han griper arket med begge hender. «Der! Den jævla registreringen! HMS ba meg finne akkurat denne. Se på tidsstempelet. Det er tidspunktet systemet skrev linja, ikke nødvendigvis da noen sto der. Hvis vi blander de to, får vi en pen tidslinje som er fullstendig forbanna ubrukelig.»";
            case "nerdomega:analyse" ->
                "Han sprer arkene utover bordet. «Jeg har ikke blitt gal! To tidslinjer, to muligheter. Jeg trenger vitnet før noen kommer og sier at dette bare er enda en av NerdOmegas konspirasjoner.»";
            case "lfpsas:vitne_notat" ->
                "Hun stryker forsiktig over papiret. «Det er mitt notat. Jeg skulle ønske jeg hadde sagt fra med en gang. Jeg så lyset og en urørlig skikkelse, men jeg vet ikke om det var et menneske eller en figur. Jeg så ikke noe ansikt, og jeg vil ikke late som jeg vet mer enn det.»";
            case "lfpsas:inventar" ->
                "Hun ser bekymret mot hagen sin. «Jeg håper ikke dette betyr at noen blir urettferdig beskyldt. Men en brikke uten signatur er jo ikke særlig betryggende, er den vel?»";
            case "xapham:skisse" ->
                "Han finner fram en digital kopi på skjermen. «Se her. Den røde ruta finnes ikke i originalfila. Den er lagt til senere. Jeg kan vise deg forskjellen mellom versjonene.»";
            case "xapham:leveranse" ->
                "Han åpner servernotatene sine. «Dette er pakken jeg flyttet. Jeg finner ingen vanlig mottakskvittering. Det betyr at noen ba meg gjøre jobben uten å etterlate den vanlige tekniske sporrekken. Ta kvitteringen til Proxmiozz. En patrulje fant noe ved sjørøverskipet.»";
            case "proximozz:sjopiratskip_manifest" ->
                "Proxmiozz legger manifestet ved siden av kvitteringen. «Samme vekt, samme tau. Samme jævla kasse, vil jeg si. Men mottakeren er skåret bort, og noen har betalt for å holde lasten ute av protokollen. Sjekk casinoets interne regnskap. Og ikke kom tilbake med at R.K. må være et navn – jeg vil ha noe som faktisk holder i en avhørsrapport.»";
            case "nerdomega:casino_regnskap" ->
                "NerdOmega leser begge postene og slutter å fikle med blyanten. «HMS skrev NORDLYS-17 i loggen også. Han fulgte altså samme spor. Det kan gi noen et motiv, men det beviser ikke at betalingen hadde noe med drapet å gjøre. Og R.K. er fortsatt ikke et navn, så slutt å stirre på de bokstavene som om de skal tilstå av seg selv.»";
            case "nerdomega:clockwork_note" ->
                "NerdOmega holder kalibreringslappen opp mot lyset. «Tre streker. Samme trykk, samme plassering. Den som skrev dette, visste nøyaktig hvordan veggklokken kunne vise én ting mens serveren lagret noe annet. Men det forteller ikke hvem som sto ved kretsen den kvelden.»";
            case "hms:operator_ledger" ->
                "RockThatClock legger hånden over nøkkelnummeret. «04-17 var en overgangsnøkkel. Slike identifikatorer kunne følge en profil mellom systemer, og rettighetene skulle ryddes etter den planlagte etterkontrollen. Ikke bland et visningsnavn med en person.» Han stanser ved notatet om gjennomgangen og lukker boken rolig. «Hvor mange andre har sett den? Og har noen tatt kopi av siden?»";
            case "hms:melding" ->
                "RockThatClock leser meldingen to ganger. «Jeg skjønner hvorfor folk tolker dette som en anklage. Men den advarer om klokkeslett, ikke om admin abuse. Vi må holde oss til det den faktisk sier.»";
            case "hms:hms_logg" ->
                "Han peker på tidsstempelet. «Dette er når systemet skrev linjen. Jeg har sagt det før: en logg er ikke et øye som ser alt. Men det betyr ikke at jeg manipulerte den.»";
            case "proximozz:cell_report" ->
                "Proxmiozz blir rød i ansiktet. «Den saken skulle aldri vært lukket på en muntlig beskjed. Brikke 04-17 ble meldt tilbake, men mottaket ble aldri signert. Jeg lot papirene passere. Finn inventarlisten – jeg vil se om det samme nummeret dukker opp der også.»";
            case "nerdomega:lab_samples" ->
                "NerdOmega legger tre prøver på rekke. «Se på det her. Blå tråd, tre streker og tre minutter. Det er et mønster, ikke et fingeravtrykk. Jeg nekter å la noen gjøre en laboratorietest om til en tilståelse.»";
            case "xapham:reactor_report" ->
                "Xapham peker på den blanke brukerkolonnen. «Jeg kan forklare strømfallet. Jeg kan forklare heisen. Jeg kan ikke trylle fram et navn som aldri ble registrert. Men nå vet vi nøyaktig hvilket tidsrom vi må kontrollere.»";
            case "proximozz:museum_catalog" ->
                "Proxmiozz blar til en gammel side. «R.K. var en kode, ikke en fyr med de initialene. Jeg har sett folk bli arrestert på mindre grunnlag, og det skal ikke skje igjen. Følg serienummeret.»";
            case "proximozz:brewery_ledger" ->
                "Proxmiozz ser på datoen og banner lavt. «Betalingen kom før Xapham fikk beskjeden. Da var dette ikke en spontan flytting. Noen hadde lagt planen før pakken kom inn døra.»";
            case "nerdomega:pub_note" ->
                "NerdOmega blir stille. «Jeg skrev den advarselen. Jeg sendte den aldri. Jeg var redd for at HMS skulle bruke den som grunn til enda en inspeksjon. Det er min del av dette rotet, og jeg skal ikke pynte på det.»";
            case "nerdomega:xmas_symbol" ->
                "NerdOmega snur kortet mot lyset fra peisen. «Det er samme hakk i den tredje streken. Jeg trodde arkivet var kastet etter den gamle juleavslutningen. Noen har tatt vare på det – eller sørget for at vi skulle finne det.»";
            case "nerdomega:classic_token" ->
                "NerdOmega holder kortet mellom to fingre. «04-17. Samme serienummer, men dette er en arkivkopi med begrenset lesetilgang. Den aktive operatørnøkkelen er noe annet. Den gamle arkivtilgangen ble aldri ryddet ordentlig bort, og kortet forteller fortsatt ikke hvem som bar det.»";
            case "lfpsas:julebjelle_1" ->
                "LFPSAS smiler. «Den første! Se etter den neste ved lyslykten. Jeg håper ikke den har frosset fast.»";
            case "lfpsas:julebjelle_2" ->
                "«To av tre!» Hun ler lett. «Den siste må ligge ved det store grantreet. Der pleier jeg å henge fuglematen.»";
            case "lfpsas:julebjelle_3" ->
                "«Alle tre! Nå blir det jul i hagen. Kom tilbake med bjellene, så skal du få en liten overraskelse.»";
            default -> "Han tar imot dokumentet og leser det nøye før han svarer.";
        };
    }

    private static DialogDataEntry createDialogEntry(String label, String displayName, String text) {
        DialogDataEntry dialog = new DialogDataEntry(label, displayName, "<dark_gray>" + text);
        dialog.setDialogOptions(new DialogOptionsData(
            true, true, true, null, null, null, DialogButtonConditionMode.HIDE));
        return dialog;
    }

    private static void addEvidenceTopic(
        DialogDataSet dialogs, DialogDataEntry evidenceMenu, String npcName, String npcId,
        String evidenceId, String question, String answerText, String interviewSuffix) {
        String label = "jul_evidence_" + evidenceId;
        String repeatLabel = "jul_evidence_repeat_" + evidenceId;

        String guidedAnswer = "<gold><bold>DOKUMENTET ER REGISTRERT</bold></gold>\n<dark_gray>"
            + "Se chatten. " + npcName + " svarer i flere meldinger, med litt tid mellom hver. "
            + "Reaksjonen blir lagret i saksjournalen. Bruk /jul luke hvis du trenger neste steg.";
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

    /**
     * Adds a one-time branch to an NPC conversation. The branch is unlocked only after
     * the player has presented the relevant clue. Both options share a choice key, so
     * selecting either one permanently hides the alternative for that player's case file.
     */
    /**
     * Adds a persistent, player-specific follow-up to an interrogation choice.
     * The NPC's later response is visible only to the player who made that choice.
     */
    private static void addChoiceAftermath(
        DialogDataSet dialogs,
        DialogDataEntry main,
        String npcName,
        String npcId,
        String branchId,
        String firstLabel,
        String firstResponse,
        String secondLabel,
        String secondResponse) {
        addChoiceAftermathOption(dialogs, main, npcName, npcId, branchId, "a", firstLabel, firstResponse);
        addChoiceAftermathOption(dialogs, main, npcName, npcId, branchId, "b", secondLabel, secondResponse);
    }

    private static void addChoiceAftermathOption(
        DialogDataSet dialogs,
        DialogDataEntry main,
        String npcName,
        String npcId,
        String branchId,
        String optionId,
        String label,
        String responseText) {
        String interviewId = "choice_" + npcId + "_" + branchId + "_" + optionId;
        String dialogId = "jul_aftermath_" + npcId + "_" + branchId + "_" + optionId;
        DialogDataEntry response = createDialogEntry(dialogId, npcName, responseText
            + "\n\n<dark_gray>Du merker at samtalen sist har endret hva personen er villig til å dele.</dark_gray>");
        response.setDialogButton(openDialogButton("Tilbake til hovedmenyen", "default", null, null));
        response.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(response);

        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, dialogId));
        DialogButtonEntry followUp = new DialogButtonEntry(
            "Følg opp det vi snakket om: " + label,
            dialogId + "_button", actions);
        main.setDialogButton(followUp.withConditions(Set.of(
            new ConditionDataEntry(INTERVIEW_CONDITION).withCustomData(interviewId))));
    }

    /**
     * Unlocks a one-time NPC response after the player has personally solved a specific
     * evidence connection and presented the relevant document to that NPC.
     */
    private static void addDeductionReaction(
        DialogDataSet dialogs,
        DialogDataEntry main,
        String npcName,
        String npcId,
        String reactionId,
        String presentedEvidence,
        String firstEvidence,
        String secondEvidence,
        String buttonText,
        String responseText) {
        String interviewId = "deduction_reaction_" + npcId + "_" + reactionId;
        String dialogId = "jul_deduction_reaction_" + npcId + "_" + reactionId;
        DialogDataEntry response = createDialogEntry(dialogId, npcName, responseText
            + "\n\n<dark_gray>Du har ikke bare funnet dokumentene – du har vist at de hører sammen.</dark_gray>");
        response.setDialogButton(openDialogButton("Tilbake til hovedmenyen", "default", null, null));
        response.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(response);

        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM, RECORD_INTERVIEW_ACTION + " " + interviewId));
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, dialogId));
        DialogButtonEntry followUp = new DialogButtonEntry(
            buttonText, dialogId + "_button", actions);
        followUp = followUp.withConditions(Set.of(
            new ConditionDataEntry(EVIDENCE_CONNECTION_CONDITION)
                .withCustomData(npcId + ":" + presentedEvidence + ":" + firstEvidence + ":" + secondEvidence),
            new ConditionDataEntry(UNASKED_INTERVIEW_CONDITION).withCustomData(interviewId)));
        main.setDialogButton(followUp);
    }

    private static void addInterrogationChoice(
        DialogDataSet dialogs,
        DialogDataEntry main,
        String npcName,
        String npcId,
        String requiredEvidence,
        String branchId,
        String firstButton,
        String firstResponse,
        String secondButton,
        String secondResponse) {
        addInterrogationChoiceOption(
            dialogs, main, npcName, npcId, requiredEvidence, branchId,
            "a", firstButton, firstResponse);
        addInterrogationChoiceOption(
            dialogs, main, npcName, npcId, requiredEvidence, branchId,
            "b", secondButton, secondResponse);
    }

    private static void addInterrogationChoiceOption(
        DialogDataSet dialogs,
        DialogDataEntry main,
        String npcName,
        String npcId,
        String requiredEvidence,
        String branchId,
        String optionId,
        String buttonText,
        String responseText) {
        String dialogId = "jul_choice_" + npcId + "_" + branchId + "_" + optionId;
        String interviewId = "choice_" + npcId + "_" + branchId + "_" + optionId;

        DialogDataEntry response = createDialogEntry(dialogId, npcName, responseText
            + "\n\n<gold><bold>ETTERFORSKNINGSMAPPEN</bold></gold>\n"
            + "<dark_gray>Dette er en tilleggsforklaring, ikke et nytt bevis. Vurder den sammen med dokumentene.</dark_gray>");
        response.setDialogButton(openDialogButton(
            "Tilbake til hovedmenyen", "default", null, null));
        response.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(response);

        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM, RECORD_INTERROGATION_CHOICE_ACTION + " " + interviewId));
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, dialogId));
        DialogButtonEntry choice = new DialogButtonEntry(
            buttonText, dialogId + "_button", actions);
        choice = choice.withConditions(Set.of(
            new ConditionDataEntry(PRESENTED_EVIDENCE_CONDITION)
                .withCustomData(npcId + ":" + requiredEvidence),
            new ConditionDataEntry(CHOICE_AVAILABLE_CONDITION)
                .withCustomData(npcId + ":" + branchId)));
        main.setDialogButton(choice);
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
