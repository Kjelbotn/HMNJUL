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
                : "§7Se etter dokumentet i item frame ved koordinatene.";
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
            if ("lfpsas".equals(npcId) && MysteryService.isGardenQuestComplete(player)) {
                MysteryService.grantGardenReward(player);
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
        ActionRegistry.register(RECORD_INTERROGATION_CHOICE_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.isEmpty()) return;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            if (data.recordInterview(player, arguments.get(0))) {
                player.displayClientMessage(Component.literal(
                    "§8[SAKSMAPPEN] §7Avhørsvalget er lagret i din personlige etterforskningsmappe."), false);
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
            if (sceneryCorpse) {
                // The dead HMS prop is part of the physical crime scene, not a gated dialogue NPC.
                conditions.removeIf(entry -> JUL_ACTIVE_CONDITION.equals(entry.customConditionId())
                    || CHAPTER_CONDITION.equals(entry.customConditionId()));
            } else {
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
            }
            displayData.setVisibilityConditionSet(new VisibilityConditionSet(conditions));
        }

        if (easyNPC.getEntity().getTags().contains("hmns_jul_dead_hms")) {
            if (easyNPC.getEasyNPCDialogData() != null) {
                easyNPC.getEasyNPCDialogData().setDialogDataSet(new DialogDataSet());
            }
            return;
        }
        ensureOpeningDialog(easyNPC);
    }

    /** All six story chapters are evidence-driven and can be completed in one session. */
    public static int chapterFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return 0;
        return storyChapterFor(player);
    }

    /** Story progress is based only on this player's collected, linked and presented evidence. */
    private static int storyChapterFor(ServerPlayer player) {
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if ((!data.hasInterview(player, "proximozz_topic_0") && !data.hasInterview(player, "proximozz_topic_2"))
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
            || !data.hasInterview(player, "proximozz_city_lead")
            || !data.hasEvidence(player, "sjopiratskip_manifest")
            || !data.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest")
            || !data.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")
            || !data.hasEvidence(player, "casino_regnskap")
            || !data.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap")
            || !data.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
            || !data.hasEvidenceConnection(player, "hms_logg", "casino_regnskap")
            || !data.hasEvidence(player, "clockwork_note")
            || !data.hasEvidenceConnection(player, "casino_regnskap", "clockwork_note")
            || !data.hasEvidenceConnection(player, "hms_logg", "clockwork_note")
            || !data.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")
            || !data.hasEvidence(player, "operator_ledger")
            || !data.hasEvidenceConnection(player, "hms_logg", "operator_ledger")
            || !data.hasEvidenceConnection(player, "clockwork_note", "operator_ledger")) return 4;

        // Chapter 6 is the integrated follow-up investigation. It only unlocks
        // after the original case is fully examined and every core hand-in is complete.
        if (!data.hasEvidenceDelivery(player, "hms", "operator_ledger")
            || !data.hasEvidence(player, "melding")
            || !data.hasEvidenceConnection(player, "hms_logg", "melding")
            || !data.hasEvidenceDelivery(player, "hms", "melding")
            || !data.hasEvidenceDelivery(player, "hms", "hms_logg")) return 5;
        return 6;
    }

    /** Retained for compatibility; story chapters are no longer calendar-gated. */
    public static boolean waitingForNextEpisode(ServerPlayer player) {
        return false;
    }

    public static String episodeTitle(int episode) {
        return switch (episode) {
            case 1 -> "Den endrede vaktlisten";
            case 2 -> "Den fjerde etasjen";
            case 3 -> "Vitnet i snøen";
            case 4 -> "Lasten som forsvant";
            case 5 -> "Klokken og den gamle operatøren";
            case 6 -> "Den siste kontrollkjeden";
            default -> "Et nytt spor";
        };
    }

    private static String episodeCliffhanger(int episode) {
        return switch (episode) {
            case 2 -> "En registrering dukker opp i en etasje som skulle være tom. Men hvem var der – og hvorfor er NerdOmega så redd for backupen sin?";
            case 3 -> "Et lys i snøværet. En skikkelse ved servicegangen. LFPSAS er sikker på hva hun så, men ikke hvem.";
            case 4 -> "NORDLYS-17 dukker opp i et skipsmanifest, et casinoregnskap og HMS sin egen logg. Han kan ha vært nær et svar – men hvem ønsket at han skulle slutte å lete?";
            case 5 -> "En gammel operatørnøkkel dukker opp under to visningsnavn. RockThatClock har en forklaring – men svarene hans skaper flere spørsmål.";
            case 6 -> "De første sporene peker mot en gammel operatørnøkkel. Nå må du teste forklaringen på tvers av politistasjonen, laboratoriet, reaktoren, museet, bryggeriet, puben og BlockParty-lobbyene.";
            default -> "Saken tar en ny vending. Følg med i neste episode.";
        };
    }

    /**
     * The accusation is unlocked only when the player has collected every clue and
     * presented the required documents to the people who can interpret them.
     */
    public static boolean isInvestigationComplete(ServerPlayer player) {
        if (player == null) return false;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());

        // All twenty main clues and their twenty-one NPC hand-ins.
        boolean allEvidenceAndDeliveries =
            (data.hasInterview(player, "proximozz_topic_0") || data.hasInterview(player, "proximozz_topic_2"))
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
            && data.hasInterview(player, "proximozz_city_lead")
            && data.hasEvidence(player, "sjopiratskip_manifest")
            && data.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")
            && data.hasEvidence(player, "casino_regnskap")
            && data.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
            && data.hasEvidence(player, "clockwork_note")
            && data.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")
            && data.hasEvidence(player, "operator_ledger")
            && data.hasEvidenceDelivery(player, "hms", "operator_ledger")
            && data.hasEvidence(player, "melding")
            && data.hasEvidenceDelivery(player, "hms", "melding")
            && data.hasEvidenceDelivery(player, "hms", "hms_logg")
            && data.hasEvidence(player, "cell_report") && data.hasEvidenceDelivery(player, "proximozz", "cell_report")
            && data.hasEvidence(player, "lab_samples") && data.hasEvidenceDelivery(player, "nerdomega", "lab_samples")
            && data.hasEvidence(player, "reactor_report") && data.hasEvidenceDelivery(player, "xapham", "reactor_report")
            && data.hasEvidence(player, "museum_catalog") && data.hasEvidenceDelivery(player, "proximozz", "museum_catalog")
            && data.hasEvidence(player, "brewery_ledger") && data.hasEvidenceDelivery(player, "proximozz", "brewery_ledger")
            && data.hasEvidence(player, "pub_note") && data.hasEvidenceDelivery(player, "nerdomega", "pub_note")
            && data.hasEvidence(player, "xmas_symbol") && data.hasEvidenceDelivery(player, "nerdomega", "xmas_symbol")
            && data.hasEvidence(player, "classic_token") && data.hasEvidenceDelivery(player, "nerdomega", "classic_token");

        // Twenty required deductions connect the original evidence with the eight
        // follow-up locations. Every answer is grounded in the documents, not a guess.
        boolean allDeductions =
            data.hasEvidenceConnection(player, "vaktliste", "hms_logg")
            && data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")
            && data.hasEvidenceConnection(player, "inventar", "skisse")
            && data.hasEvidenceConnection(player, "skisse", "leveranse")
            && data.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest")
            && data.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap")
            && data.hasEvidenceConnection(player, "hms_logg", "casino_regnskap")
            && data.hasEvidenceConnection(player, "hms_logg", "clockwork_note")
            && data.hasEvidenceConnection(player, "casino_regnskap", "clockwork_note")
            && data.hasEvidenceConnection(player, "hms_logg", "operator_ledger")
            && data.hasEvidenceConnection(player, "clockwork_note", "operator_ledger")
            && data.hasEvidenceConnection(player, "hms_logg", "melding")
            && data.hasEvidenceConnection(player, "cell_report", "inventar")
            && data.hasEvidenceConnection(player, "lab_samples", "hms_logg")
            && data.hasEvidenceConnection(player, "reactor_report", "clockwork_note")
            && data.hasEvidenceConnection(player, "museum_catalog", "casino_regnskap")
            && data.hasEvidenceConnection(player, "brewery_ledger", "sjopiratskip_manifest")
            && data.hasEvidenceConnection(player, "pub_note", "analyse")
            && data.hasEvidenceConnection(player, "xmas_symbol", "clockwork_note")
            && data.hasEvidenceConnection(player, "classic_token", "operator_ledger");

        return allEvidenceAndDeliveries && allDeductions;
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
        return surfaceObjective + " §6Beviset er gravd ned ved " + location
            + ". Finn den markerte dekkblokken og grav akkurat denne blokken opp med en spade. "
            + "Da kommer en kiste til syne i hullet. Høyreklikk kisten for å hente dokumentet.";
    }

    /** A single concrete next step for the player's own investigation. */
    public static String objectiveFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) {
            return "Start etterforskningen med /jul, og oppsøk Proxmiozz på politistasjonen.";
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasInterview(player, "proximozz_topic_0") && !data.hasInterview(player, "proximozz_topic_2")) {
            return "Oppsøk Proxmiozz på politistasjonen. Velg «Jeg vil stille ett spørsmål», og spør: «Hva vet politiet om kvelden HMS døde?»";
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
        if (!data.hasInterview(player, "proximozz_city_lead")) {
            return "Gå tilbake til Proxmiozz på politistasjonen. Vis ham leveringskvitteringen og spør hva patruljen fant ved sjørøverskipet.";
        }
        if (!data.hasEvidence(player, "sjopiratskip_manifest")) {
            return clueSearchObjective(player, "sjopiratskip_manifest", "Undersøk lasterommet på sjørøverskipet i sentrum. Se etter et dokument som ikke hører til skipets vanlige papirer.");
        }
        if (!data.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest")) {
            return "Sammenlign vekten og emballasjesporene på leveringskvitteringen og skipsmanifestet. Velg den forklaringen som bevisene støtter.";
        }
        if (!data.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")) {
            return "Ta manifestet tilbake til Proxmiozz. Han kan vurdere transportsporet før du følger pengene.";
        }
        if (!data.hasEvidence(player, "casino_regnskap")) {
            return clueSearchObjective(player, "casino_regnskap", "Undersøk casinoets regnskapsområde i sentrum. Let etter en løs side eller en skjult kassabok med referansen NORDLYS-17.");
        }
        if (!data.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap")) {
            return "Sammenlign manifestet med casinoets regnskap. Finn ut hva NORDLYS-17 og de delte betalingene faktisk beviser – og hva de ikke beviser.";
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")) {
            return "Ta regnskapssiden med til NerdOmega. Be ham kontrollere om betalingene kan knyttes til samme forsendelse.";
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "casino_regnskap")) {
            return "Legg HMS sin vedlikeholdslogg ved siden av casino-regnskapet. Begge viser NORDLYS-17. Hva forteller det om hva HMS kan ha undersøkt?";
        }
        if (!data.hasEvidence(player, "clockwork_note")) {
            return clueSearchObjective(player, "clockwork_note", "Undersøk veggklokken i fjerde etasje. Se etter en tønne eller et skjult rom bak redstone-lampen og klokkemekanismen.");
        }
        if (!data.hasEvidenceConnection(player, "casino_regnskap", "clockwork_note")) {
            return "Sammenlign R.K.-merket på kalibreringslappen med casinoets regnskap. Hva er det samme – og hva beviser det ikke?";
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "clockwork_note")) {
            return "Sammenlign tre-strek-merket på kalibreringslappen med notatet i HMS sin vedlikeholdslogg. Vurder hva det forteller om klokkejusteringen.";
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")) {
            return "Ta kalibreringslappen med til NerdOmega. Be ham sammenligne merket med loggen.";
        }
        if (!data.hasEvidence(player, "operator_ledger")) {
            return clueSearchObjective(player, "operator_ledger", "Undersøk det låste tekniske rommet ved fjerde etasje. Let etter en tønne med en gammel operatørprotokoll og en skrapt navnelapp.");
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "operator_ledger")) {
            return "Sammenlign operatørnøkkelen i protokollen med HMS-signaturen i vedlikeholdsloggen. Er dette samme tilgang – eller kan nøkkelen ha vært delt?";
        }
        if (!data.hasEvidenceConnection(player, "clockwork_note", "operator_ledger")) {
            return "Sammenlign R.K.-merket på kalibreringslappen med nøkkelen i operatørprotokollen. Hva kan du si om den gamle identiteten?";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "operator_ledger")) {
            return "Ta den gamle operatørprotokollen med til RockThatClock i fjerde etasje. Spør hvorfor nøkkelen fortsatt var aktiv.";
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
        if (!data.hasEvidence(player, "cell_report")) return clueSearchObjective(player, "cell_report", "Undersøk fengselscellene i første etasje på politistasjonen. Se under benken i celle to.");
        if (!data.hasEvidenceConnection(player, "cell_report", "inventar")) return "Sammenlign avhørsnotatet fra cellene med inventarlisten. Hva viser manglende signert retur – og hva beviser det ikke? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "proximozz", "cell_report")) return "Legg avhørsnotatet fra cellene fram for Proxmiozz.";
        if (!data.hasEvidence(player, "lab_samples")) return clueSearchObjective(player, "lab_samples", "Gå til NerdOmegas lab og finn arket fra de tre teststasjonene.");
        if (!data.hasEvidenceConnection(player, "lab_samples", "hms_logg")) return "Sammenlign laboratoriets tester med vedlikeholdsloggen. Hva støtter tråd-, symbol- og tidslikhetene – og hva kan de ikke identifisere? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "nerdomega", "lab_samples")) return "Ta laboratoriets sammenligningsark med til NerdOmega.";
        if (!data.hasEvidence(player, "reactor_report")) return clueSearchObjective(player, "reactor_report", "Ta heisen ned til Xaphams kontrollrom ved reaktoren og finn strøm- og heisrapporten.");
        if (!data.hasEvidenceConnection(player, "reactor_report", "clockwork_note")) return "Sammenlign strøm- og heisrapporten med kalibreringslappen. Hva forklarer strømfallet, og hva viser den manuelle kretsen? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "xapham", "reactor_report")) return "Vis strøm- og heisrapporten til Xapham.";
        if (!data.hasEvidence(player, "museum_catalog")) return clueSearchObjective(player, "museum_catalog", "Undersøk Proxmiozz Militærmuseum og finn katalogsiden over gamle operatørmerker.");
        if (!data.hasEvidenceConnection(player, "museum_catalog", "casino_regnskap")) return "Sammenlign museets forklaring av R.K.-koden med casino-regnskapet. Hvorfor er initialene ikke nok til å identifisere mottakeren? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "proximozz", "museum_catalog")) return "Ta museumskatalogen med til Proxmiozz.";
        if (!data.hasEvidence(player, "brewery_ledger")) return clueSearchObjective(player, "brewery_ledger", "Bruk jetpack for å komme ned i kjelleren på Proxmiozz bryggeri. Finn den gamle fraktboken.");
        if (!data.hasEvidenceConnection(player, "brewery_ledger", "sjopiratskip_manifest")) return "Sammenlign fraktbokens dato og vekt med skipsmanifestet. Hva støtter at transporten var planlagt – og hva vet vi fortsatt ikke? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "proximozz", "brewery_ledger")) return "Vis fraktboken fra bryggeriet til Proxmiozz.";
        if (!data.hasEvidence(player, "pub_note")) return clueSearchObjective(player, "pub_note", "Gå til NerdOmegas pub og finn notatet han skrev før HMS døde.");
        if (!data.hasEvidenceConnection(player, "pub_note", "analyse")) return "Sammenlign NerdOmegas advarsel fra puben med den uferdige analysen. Hva vet han, og hva vet vi ikke om meldingen? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "nerdomega", "pub_note")) return "Ta notatet med til NerdOmega på puben.";
        if (!data.hasEvidence(player, "xmas_symbol")) return clueSearchObjective(player, "xmas_symbol", "Undersøk BlockParty XMAS-lobbyen og finn symbolkortet blant juledekorasjonene.");
        if (!data.hasEvidenceConnection(player, "xmas_symbol", "clockwork_note")) return "Sammenlign XMAS-kortets dato med tre-strek-merket på kalibreringslappen. Hva kan kortet datere – og hva kan det ikke bevise? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "nerdomega", "xmas_symbol")) return "Ta symbolkortet med til NerdOmega.";
        if (!data.hasEvidence(player, "classic_token")) return clueSearchObjective(player, "classic_token", "Åpne BlockParty med /bp og gå til CLASSIC-lobbyen. Hent operatørkortet fra item frame og ta det med tilbake. Ikke start en match. Hvis lobbyen tvinger deg inn i en kamp eller du ikke får tatt kortet med ut, finn reservekopien i NerdOmegas lab.");
        if (!data.hasEvidenceConnection(player, "classic_token", "operator_ledger")) return "Sammenlign serienummeret på CLASSIC-kortet med operatørprotokollen. Hva følger nøkkelen – og hva identifiserer den ikke? Svar på spørsmålet i chatten.";
        if (!data.hasEvidenceDelivery(player, "nerdomega", "classic_token")) return "Legg operatørkortet fram for NerdOmega. Hvis du brukte reservekopien, leverer du det i labben.";
        return isInvestigationComplete(player)
            ? "Etterforskningen er komplett. Les /jul sak og lever en begrunnet teori med /jul teori <navn> <begrunnelse>."
            : "Gå gjennom etterforskningsmappen med /jul bevis og saksoversikten med /jul sak.";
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
            case "proximozz" -> chapter >= 1;
            case "nerdomega" -> chapter >= 1;
            case "lfpsas" -> chapter >= 2;
            case "xapham" -> chapter >= 3;
            case "hms" -> chapter >= 4;
            default -> true;
        };
    }

    /**
     * Returns the next uncollected main clue that the player is currently allowed to find.
     * The explicit order mirrors objectiveFor() and avoids alphabetical clue ordering.
     */
    public static String nextEvidenceIdFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return null;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        for (String id : List.of(
            "vaktliste", "hms_logg", "analyse", "vitne_notat", "inventar", "skisse",
            "leveranse", "sjopiratskip_manifest", "casino_regnskap", "clockwork_note",
            "operator_ledger", "melding", "cell_report", "lab_samples", "reactor_report",
            "museum_catalog", "brewery_ledger", "pub_note", "xmas_symbol", "classic_token")) {
            if (!data.hasEvidence(player, id) && VirtualEvidenceService.isAvailableFor(player, id)) {
                return id;
            }
        }
        return null;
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
            case 3 -> "§aKAPITTEL 3 – VITNET I SNØEN §8» §fTidslinjen har et hull. LFPSAS så lys og en skikkelse, men kunne ikke identifisere personen. Snakk med henne og finn ut hva hun faktisk kan bekrefte – ikke hva andre tror hun så.";
            case 4 -> "§aKAPITTEL 4 – LASTEN SOM FORSVANT §8» §fXaphams kvittering leder til sjørøverskipet og casinoet. NORDLYS-17 binder transporten til et skjult pengespor. Følg dokumentene – men ikke gjør «R.K.» om til et navn ennå.";
            case 5 -> "§aKAPITTEL 5 – KLOKKEN OG OPERATØREN §8» §fEn redstone-krets kan forklare tidsforskjellen. En gammel operatørnøkkel finnes under to visningsnavn. Finn ut hvem som hadde kontroll over den, og hvorfor den aldri ble trukket tilbake.";
            case 6 -> "§aKAPITTEL 6 – DEN SISTE KONTROLLKJEDEN §8» §fDen første delen av saken er ferdig, men den gamle nøkkelen dukker opp flere steder. Nå skal du kontrollere den mot avhørsnotatet, laboratoriet, reaktoren, museet, bryggeriet, puben og BlockParty-arkivene. Hvert nytt funn skal leveres og kobles til et tidligere bevis.";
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
            greeting = "Sett deg. Kaffe? Nei? Greit. HMS er død, og jeg skal liksom holde hodet kaldt. Han var en jævla kontrollfrik. Folk kalte det admin abuse, jeg kalte det et problem som fikk vokse fordi altfor mange – meg inkludert – lot ham holde på. Jeg har fortsatt en rakettsak, et par manglende rapporter og en uniform jeg burde ha levert inn. Så nei, jeg er ikke noe glansbilde. Men jeg vil vite hvem som var i fjerde etasje, hvem som flyttet den forbanna kassa, og hvorfor noen har vært så nøye med å rote til klokkeslettene.";
            topics = new String[][] {
                {"Hva vet politiet om kvelden HMS døde?", "HMS ble funnet i fjerde etasje etter juleforberedelsene. Etasjen skulle være tom. Vaktlisten sier én ting, vedlikeholdsloggen noe annet, og en pakke ble flyttet inn uten at noen skrev under. Jeg har tre motstridende forklaringer og null lyst til å gjette. Vi begynner med papirene."},
                {"Hva var det første som ikke stemte?", "Vaktlisten var endret etter utskrift. Ikke en liten rettelse med initialer – noen har skrevet over en adgangsperiode og latt som ingenting. HMS likte å ha oversikt over absolutt alt. Litt ironisk at hans egne papirer er så jævla rotete."},
                {"Var HMS så korrupt som folk sier?", "Korrupt? Han hadde adminrettigheter og brukte dem som om serveren var hans private kongerike. Han kunne teleportere folk til inspeksjon, åpne inventar, kreve forklaringer og holde på til folk ga opp. De inspeksjonene var ren tortur for enkelte. HMS kalte det orden. Spillerne kalte det admin abuse. Jeg har sett begge sider – og jeg later ikke som jeg alltid stoppet ham."},
                {"Hva synes du om NerdOmega?", "Han er en paranoid skrue. Hvis en fakkel blafrer, tror han HMS har installert overvåking i redstone-nettet. Men han er skarpere enn han ser ut. Han legger merke til små detaljer. Bare ikke gi ham kaffe etter midnatt; da får du en tre timers forelesning om skjulte command blocks."},
                {"Hvor finner jeg vaktlisten?", "Den siste kopien ble lagt til side her på stasjonen før juleavslutningen. Jeg kan sende deg punktet. Velg koordinatspørsmålet, så får du stedet i chatten. Og prøv å ikke rote bort denne også – jeg har allerede nok papirarbeid."},
                {"Hva med rakettene du sendte mot HMS sin base?", "Så NerdOmega har begynt å snakke om det også? Ja, jeg sendte opp noen raketter mot basen hans. Han hadde nettopp gjennomført enda en av de forbanna inspeksjonene, og jeg var lei. Det var en markering, ikke et attentat. Jeg vet hvordan det ser ut, og jeg vet at jeg ikke akkurat har rent mel i posen. Men ikke bland mine raketter inn i en tidslinje før du har bevis."},
                {"Hva lå i fengselscellene?", "En gammel internrapport. Den viser at en adgangsbrikke ble meldt savnet, men saken ble lukket uten at noen så brikken fysisk. Det er pinlig. Jeg signerte på rutiner jeg burde ha kontrollert bedre."},
                {"Hvorfor har du et militærmuseum?", "R.K. var en gammel operatørkode i kontrollsystemet, ikke et vanlig navn. Flere personer kunne bruke samme kode. Ikke arrester alfabetet, for faen."},
                {"Hva skjuler du i bryggeriet?", "Gamle fraktbøker og dårlig samvittighet. Du trenger jetpack for å komme ned. Hvis du finner en bok der, les den før du kommer og kaller meg korrupt. Jeg har gjort dumme ting, men det betyr ikke at jeg drepte HMS."},
                {"Hvorfor lot HMS holde på med inspeksjonene?", "Fordi det var enklere å la ham gjøre jobben enn å ta kampen hver eneste kveld. Jeg er politimann her, men jeg er ikke helgen i uniform. Noen ganger så jeg en inspeksjon gå for langt og lot som jeg ikke så det. Det er min del av dritten. Men jeg vil fortsatt finne ut hvem som drepte ham."},
            };
            coordinateHintTopics = Map.of(4, "vaktliste");
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "Endelig! Lukk døra. Nei, helt igjen. Takk. Jeg vet ikke hvem som lytter, men serverlogger har en tendens til å dukke opp akkurat når man ikke vil. HMS er død, og alle later som inspeksjonene hans bare var litt strenge. Bullshit. Han brukte adminrettighetene som et våpen, og folk lot som ingenting fordi det var enklere. Jeg har tre backupkopier, to tidslinjer og en kaffekopp som sannsynligvis har utviklet eget liv. Nå har vi kanskje en åpning. Men hvis du kommer med «jeg bare føler at det var ham», så kaster jeg deg ut. Vi trenger bevis, for faen.";
            topics = new String[][] {
                {"Hva ba HMS deg undersøke?", "Han ba meg sammenligne vaktlisten med vedlikeholdsloggen. Han sa det var en rutinesjekk. Jeg tror han ville vite om jeg hadde oppdaget at noen hadde vært i fjerde etasje uten å stå på lista. Jeg fant en registrering – og etterpå var han plutselig veldig interessert i hva jeg hadde på arbeidsbordet mitt. Tilfeldig? Neppe."},
                {"Hvorfor tror du HMS drev med admin abuse?", "Fordi jeg så det. Han kalte det inspeksjoner: teleporterte folk inn, sjekket kister og inventar, krevde at de forklarte seg og truet med å stenge tilgangen hvis de ikke samarbeidet. Folk sto der i evigheter mens han lette etter regelbrudd ingen andre hadde sett. Det var ikke moderering. Det var maktdemonstrasjon med OP."},
                {"Hva var så spesielt med vedlikeholdsloggen?", "Den viser en aktivitet i fjerde etasje mens vaktlisten sier at etasjen skulle være tom. Men pass på: systemet kan lagre tidspunktet en linje ble skrevet, ikke når handlingen faktisk skjedde. Jeg har to tidslinjer på veggen. Begge kan være feil. Det er derfor jeg trenger deg."},
                {"Stoler du egentlig på Proxmiozz?", "Stoler på ham? Han er politiet, og han sender raketter mot HMS sin base når han blir sur. Han har mer enn én hemmelighet i uniformslomma. Men han har tilgang til originalene og kjenner rutinene. Jeg tror han vet mer enn han sier. Jeg tror også han er redd for at noen skal spørre hvorfor han lot HMS holde på."},
                {"Hvor finner jeg vitnenotatet?", "LFPSAS skrev ned det hun så. Hun er den eneste som ikke begynte med en teori før hun hadde sett noe. Notatet skal ligge mellom huset hennes og låven min. Jeg kan sende søkepunktet. Velg koordinatspørsmålet – og ikke stol blindt på kompasset. Jeg har en teori om kompass også."},
                {"Hva tror du egentlig skjedde med HMS?", "Jeg tror han fant ut at noen hadde brukt systemet hans til å skjule en bevegelse gjennom bygget. Kanskje pakken, kanskje adgangsbrikken, kanskje begge. Så begynte han å rydde i loggene. Eller noen ryddet for ham. Jeg har tegnet opp seks mulige scenarier og tre av dem involverer en falsk backup. Ikke spør hvorfor. Jeg har dokumentasjon. Mesteparten."},
                {"Hva testet du i laboratoriet?", "Tråden, symbolet og tidsstemplene. Tråden matcher tauet godt nok til at jeg vil følge transportsporet, symbolet dukker opp flere steder, og klokkene må behandles som to forskjellige kilder. Det er faktisk vitenskap, for faen."},
                {"Hvorfor skrev du til HMS?", "Jeg advarte ham om NORDLYS-17 og servicegangen. Jeg trodde han kom til å vente til vi hadde kontroll på nøkkelsporet. Så sluttet han å svare. Jeg burde ha gått til politiet, men orket ikke en ny runde med inspeksjoner."},
                {"Hva vet du om BlockParty-lobbyene?", "XMAS-kortet og Classic-kortet er gamle arkivbiter. Ikke spill en hel jævla runde for å finne et papir. Finn item-framen, ta med kortet og kom tilbake. Hvis lobbyen starter kamp, bruk reservekopien jeg har lagt i labben."},
                {"Hvorfor er du så sikker på at noen følger med?", "Fordi hver gang jeg nevner inspeksjonene, forsvinner en logglinje eller noen spør hvorfor jeg fortsatt har gamle serverkopier. Kan det være vanlig opprydding? Selvfølgelig. Kan det være HMS sitt gamle system som fortsatt kjører en skjult jobb? Også mulig. Jeg sier ikke at jeg har bevis. Jeg sier at jeg ikke sletter backupene mine."}
            };
            coordinateHintTopics = Map.of(4, "vitne_notat");
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Hei! Pass på trappa, det er litt glatt. Jeg skulle egentlig bare vanne de siste blomstene før frosten tok dem, men så begynte alle å spørre om den kvelden. Jeg vil ikke krangle med noen. Jeg vil bare at folk skal være snille med hverandre – og at hagen min får stå i fred.";
            topics = new String[][] {
                {"Hva så du utenfor HMS HQ?", "Jeg var ute og sjekket hagebedet mitt. Det var et varmt lys i fjerde etasje, selv om bygget skulle være tomt. Så så jeg en skikkelse ved servicegangen. Jeg kunne ikke se ansiktet, og jeg vil ikke gjette. Jeg skrev det ned fordi det føltes viktig."},
                {"Hvorfor er tidspunktet i notatet usikkert?", "Det blinket i lysene, og klokken i gangen virket helt rar etterpå. Jeg skrev ned det den viste, men kanskje den hadde stoppet. Jeg er sikker på at jeg så lyset. Jeg er ikke sikker på klokkeslettet."},
                {"Hva syntes du om HMS sine inspeksjoner?", "Jeg prøvde alltid å være hyggelig. Jeg tilbød ham te og viste ham hagen, men han begynte å kontrollere alt mulig – til og med om blomsterbedet mitt var plassert riktig og om jeg hadde satt en benk for nær gangveien. Han sa det var regler. Jeg syntes det var litt skummelt å si imot. Jeg ville bare passe plantene mine."},
                {"Hvorfor sa du ikke fra tidligere?", "Jeg liker ikke bråk. Når folk begynner å rope om regler og rettigheter, blir jeg bare stille. Jeg tenkte at hvis jeg var grei, så ville de la meg være i fred. Men jeg skulle kanskje ha sagt fra da jeg så lyset. Jeg er lei meg for at jeg ikke gjorde det."},
                {"Hva kan inventarlisten fortelle?", "Jeg forstår ikke alle numrene, men jeg kan se at én adgangsbrikke ikke har noen signatur ved retur. Det betyr vel at ingen skrev under? Jeg håper bare ikke noen blir beskyldt uten at vi vet sikkert. Det har vært nok uvennskap allerede."},
                {"Hva bar skikkelsen ved servicegangen?", "Jeg tror det var noe langt og mørkt over skulderen. Kanskje en sekk eller et sammenrullet teppe. Jeg så bare ryggen, og det var dårlig lys. Jeg vil ikke at dere skal skrive at jeg så en bestemt person."},
                {"Hørte du noe etter lysglimtet?", "Ja, en metallport smalt. Det var en tydelig lyd, men jeg vet ikke om den kom fra servicegangen eller fra heisen. Jeg var redd for å gå nærmere."},
                {"Kan jeg hjelpe deg med litt julepynt?", "Å, hadde du gjort det? Jeg mistet tre små bjeller fra julelenken min da jeg ryddet i hagen før snøen kom. Jeg tror de ligger et sted mellom blomsterbedet, lyslykten og grantreet. Jeg vil så gjerne henge dem opp før julaften. Hvis du finner alle tre, har jeg en liten overraskelse til deg. Bare pass på de glatte steinene!"}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Jeg har åpnet en kopi av serverloggen. Ikke rør tastaturet – det er allerede nok folk som har trykket på ting de ikke forstår. Jeg driver med konfigurasjon, plugins, backups og nettverk. HMS ba meg flytte en pakke før juleavslutningen. Nå er han død, skissen min er tuklet med, og jeg har fått spørsmål om den samme jævla kassa fra fire forskjellige personer. Jeg vil gjerne vite hvem som ga beskjeden, men jeg vil enda heller vite hvorfor ingen krevde en signatur.";
            topics = new String[][] {
                {"Hvorfor tegnet du skissen av HMS HQ?", "Jeg lagde grunnskissen for å planlegge kabling og teknisk adkomst. Den røde ruta er ikke min. Den ble lagt til etterpå og går fra varemottaket via servicegangen opp mot fjerde etasje. Jeg kan skille originalstreken fra det nye blekket – det er ikke samme verktøy."},
                {"Hvorfor flyttet du pakken?", "Jeg fikk beskjed om å flytte en forseglet pakke fra varemottaket. Beskjeden kom gjennom en intern kanal, men det står ikke en vanlig bestilling i systemet. Jeg satte den fra meg der jeg fikk beskjed. Jeg åpnet den ikke. I ettertid burde jeg ha krevd en kvittering."},
                {"Kan serverloggene fortelle hvem som ga beskjeden?", "Kanskje. Jeg har tilgang til tekniske logger, men de er ikke en magisk sannhetsmaskin. En logg kan vise hvilken konto som sendte en kommando, ikke nødvendigvis hvem som satt bak tastaturet. Jeg kan lete etter tidsstempler, backupspor og endringer i konfigurasjonen. Men jeg trenger et konkret tidsrom."},
                {"Hadde HMS tilgang til å endre loggene?", "HMS hadde rettigheter til å administrere serveren. Det betyr ikke automatisk at han endret noe, men det betyr at han kunne. Jeg har sett inspeksjoner bli gjennomført med kommandoer som vanlige spillere aldri ville hatt tilgang til. Jeg holdt meg stort sett til drift og feilsøking. Stort sett."},
                {"Hva vet du om Proxmiozz sine raketter?", "Jeg så spor etter rakettoppskyting ved HMS sin base. Det er mulig å finne igjen i enkelte logger hvis hendelsen ikke er overskrevet. Proxmiozz kaller det sikkert fyrverkeri. Serveren kaller det en hendelse som må loggføres."},
                {"Hva skjedde i kontrollrommet ved reaktoren?", "Det var et kort spenningsfall og en heistur. Reaktorsikkerheten holdt. Heisloggen mangler brukerfelt, så den forteller oss at noen reiste – ikke hvem. Ta heisen ned og finn rapporten selv."},
                {"Hvorfor krevde du ikke en signatur?", "Fordi beskjeden så ut til å komme fra en konto jeg stolte på. Jeg tenkte at det var en intern hastejobb. Det var dumt. Jeg har ikke tenkt å gjenta den feilen, og jeg tar ikke ansvar for noe jeg ikke faktisk gjorde."},
                {"Hva er det viktigste vi bør undersøke teknisk?", "Rekkefølgen. Ikke bare hvem som hadde OP, men når en konto var aktiv, når en logg ble skrevet, når pakken ble flyttet og når backupen ble tatt. Hvis noen har ryddet opp etterpå, kan en backup fra før endringen avsløre det. Jeg skal sjekke hva som er mulig uten å ødelegge produksjonsserveren."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "Så det er meg du vil snakke med. Før vi begynner: Jeg er lei av at folk kaller meg HMS, korrupt eller admin-abuser fordi de har funnet et gammelt navnefragment. Jeg er ikke HMS. Jeg har ikke byttet navn for å slippe unna noe. Jeg vet at de gamle inspeksjonene gikk for langt, men ikke stå her og kall meg en maktmisbruker og forvent at jeg skal smile. Legg fram bevisene, så svarer jeg. Rykter får du ikke en tilståelse ut av.";
            topics = new String[][] {
                {"Hvorfor gjennomførte du så mange inspeksjoner?", "Fordi reglene ikke håndhever seg selv. Folk bygde ting som ødela områder, misbrukte rettigheter eller skapte problemer for andre. Jeg sjekket det som måtte sjekkes. Kunne jeg vært mer diplomatisk? Ja. Men alternativet var at serveren ble et sted der de høyeste ropte høyest og gjorde som de ville."},
                {"Brukte du adminrettighetene mot spillere?", "Jeg brukte adminverktøy for å undersøke rapporter og kontrollere at serveren fungerte. Noen opplevde det som maktmisbruk fordi de ble teleportert eller måtte vente mens jeg sjekket inventaret deres. Jeg skjønner at det føltes ubehagelig. Men jeg prøvde å håndheve reglene, ikke å plage folk. Det er en forskjell, selv om jeg ikke alltid traff riktig."},
                {"Var inspeksjonene egentlig tortur?", "Det ordet er voldsomt. Jeg ba folk vente, svarte på spørsmål og gikk gjennom det som var relevant. Jeg kan ikke nekte for at noen inspeksjoner dro ut altfor lenge. Men jeg gjorde det fordi jeg ville beskytte serveren. Jeg skulle ønske folk husket hvor mange problemer som aldri nådde dem fordi noen tok jobben."},
                {"Hva sier du til anklagen om admin abuse?", "At jeg ikke alltid var perfekt, men at det ikke er det samme som at alt jeg gjorde var abuse. Jeg hadde ansvar for serveren. Jeg tok avgjørelser som folk mislikte. Hvis jeg gjorde feil, burde de dokumenteres. Ikke gjør rykter om til bevis bare fordi mange gjentar dem."},
                {"Hvorfor var du opptatt av leveransen og loggene?", "Fordi serveren var et bra sted bare hvis ting fungerte og folk kunne stole på systemene. Jeg så en leveranse som ikke var ført riktig, og en aktivitet i fjerde etasje som ikke passet med vaktlisten. Jeg ba Proxmiozz og NerdOmega undersøke det. Jeg ville finne ut hva som hadde skjedd før det ble et nytt rykte om meg."},
                {"Er du egentlig HMS under et nytt navn?", "Nei. Og jeg er lei av å bli spurt som om et navnefragment er en dom. Jeg er ikke en korrupt admin som har byttet navn for å slippe unna. En gammel nøkkel kan bli overført uten at et menneske blir det. Hvis du vil anklage meg, kom med mer enn en jævla likhet i en protokoll."},
                {"Hva gjør du hvis noen kaller deg admin-abuser?", "Da ber jeg dem dokumentere det. Jeg nekter ikke for at HMS sine inspeksjoner gikk for langt. Men jeg er ikke HMS, og jeg er ikke ansvarlig for alt han gjorde. Ikke stå her og kall meg korrupt fordi du har bestemt deg på forhånd."},
                {"Og Proxmiozz sine raketter mot basen din?", "Ja, jeg vet om dem. Han kaller det en spøk. Jeg kaller det en hendelse som skulle vært rapportert. Jeg lot det ligge fordi jeg ikke ønsket enda en konflikt. Kanskje det var dumt. Men rakettene beviser ikke at han gjorde noe med leveransen eller dødsfallet."}
            };
        } else {
            npcId = "vitne";
            greeting = "Jeg kan kanskje hjelpe, men vi må holde oss til det vi faktisk vet.";
            topics = new String[][] {
                {"Hva vet du?", "Vi må undersøke dokumentene og snakke med dem som var der."}
            };
        }

        String sceneId = switch (npcId) {
            case "proximozz" -> "proxmiozz_office";
            case "nerdomega" -> "nerdomega_bunker";
            case "lfpsas" -> "lfpsas_garden";
            case "xapham" -> "xapham_serverroom";
            case "hms" -> "rockthatclock_fourth_floor";
            default -> null;
        };
        String sceneLine = switch (npcId) {
            case "proximozz" -> "Proxmiozz nikker mot døra. «Hvis du vil, kan vi ta papirene på kontoret. Jeg liker ikke å ha dem liggende framme her.»";
            case "nerdomega" -> "NerdOmega senker stemmen. «Jeg kan vise deg backupene i bunkeren. De ligger tryggere der inne – og nei, jeg overdriver ikke.»";
            case "lfpsas" -> "LFPSAS smiler forsiktig. «Jeg kan vise deg hvor jeg fant notatet. Bare pass på isen ved trappa.»";
            case "xapham" -> "Xapham peker mot basen. «Jeg kan vise deg originalfila på serverrommet hvis du vil.»";
            case "hms" -> "RockThatClock ser mot trappa. «Vi kan ta dette i fjerde etasje. Det er på tide at du ser stedet selv.»";
            default -> null;
        };
        String openingText = sceneId == null ? greeting
            : greeting + "\n\n" + sceneLine
                + "\n\n<dark_gray>Hvis arrangøren har satt opp en følge-rute, kan du velge å følge meg. Du kan også avslutte samtalen og gå videre på egen hånd.</dark_gray>";
        DialogDataSet dialogs = new DialogDataSet();
        DialogDataEntry main = createDialogEntry("default", displayName, openingText);
        if (sceneId != null) {
            // The scene's "Lukk samtalen" action is the close control: closing it starts the escort.
            main.setDialogOptions(new DialogOptionsData(
                false, false, true, null, null, null, DialogButtonConditionMode.HIDE));
        }
        DialogDataEntry evidenceMenu = createDialogEntry(
            "jul_evidence", displayName, "Hvilket dokument vil du legge fram? Velg ett om gangen. Når du har spurt om noe, forsvinner spørsmålet fra listen.");

        main.setDialogButton(openDialogButton(
            "Jeg vil stille ett spørsmål", "jul_questions_1", null, null));
        main.setDialogButton(openDialogButton(
            "Jeg har et dokument eller et nytt spor", "jul_evidence", null, null));
        if ("proximozz".equals(npcId)) {
            DialogDataEntry cityLead = createDialogEntry("jul_city_lead", displayName,
                "Proxmiozz legger leveringskvitteringen ved siden av et patruljenotat. «Xapham flyttet pakken, men den forsvant ikke. En patrulje så aktivitet ved sjørøverskipet etter stengetid. Jeg vil at du undersøker lasterommet. Se etter manifest, vekt eller emballasje som kan knytte skipet til pakken. Ikke anta at den som var om bord, er den som drepte HMS.»\\n\\n«Når du har funnet manifestet, kommer du tilbake hit. Da følger vi pengesporet videre.»");
            ActionDataSet cityRouteActions = new ActionDataSet();
            cityRouteActions.add(new ActionDataEntry(ActionDataType.CUSTOM, START_SCENE_ACTION + " proximozz_city"));
            cityRouteActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
            DialogButtonEntry cityRoute = new DialogButtonEntry(
                "Følg Proxmiozz til sentrum", "jul_city_route", cityRouteActions);
            cityRoute = cityRoute.withConditions(Set.of(
                new ConditionDataEntry(SCENE_WAYPOINT_CONDITION).withCustomData("proximozz_city")));
            cityLead.setDialogButton(cityRoute);
            cityLead.setDialogButton(new DialogButtonEntry("Jeg går selv til sjørøverskipet", DialogButtonType.CLOSE));
            dialogs.addDialog(cityLead);

            ActionDataSet leadActions = new ActionDataSet();
            leadActions.add(new ActionDataEntry(ActionDataType.CUSTOM, RECORD_INTERVIEW_ACTION + " proximozz_city_lead"));
            leadActions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, "jul_city_lead"));
            DialogButtonEntry leadButton = new DialogButtonEntry(
                "Jeg har levert kvitteringen. Hva fant patruljen i sentrum?", "jul_city_lead_button", leadActions);
            leadButton = leadButton.withConditions(Set.of(
                new ConditionDataEntry(PRESENTED_EVIDENCE_CONDITION).withCustomData("xapham:leveranse"),
                new ConditionDataEntry(UNASKED_INTERVIEW_CONDITION).withCustomData("proximozz_city_lead")));
            main.setDialogButton(leadButton);
        }
        if (sceneId != null) {
            ActionDataSet followActions = new ActionDataSet();
            followActions.add(new ActionDataEntry(ActionDataType.CUSTOM, START_SCENE_ACTION + " " + sceneId));
            followActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
            DialogButtonEntry followButton = new DialogButtonEntry(
                "Følg meg langs den oppsatte ruten", "jul_follow_scene_" + sceneId, followActions);
            followButton = followButton.withConditions(Set.of(
                new ConditionDataEntry(SCENE_WAYPOINT_CONDITION).withCustomData(sceneId)));
            main.setDialogButton(followButton);
            main.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        } else {
            main.setDialogButton(new DialogButtonEntry("Avslutt samtalen", DialogButtonType.CLOSE));
        }

        // Optional, player-specific interrogation choices unlock after the relevant evidence
        // has been presented. Either approach is valid; choosing one hides the alternative.
        switch (npcId) {
            case "proximozz" -> addInterrogationChoice(
                dialogs, main, displayName, npcId, "vaktliste", "accountability",
                "Konfronter ham: Hvorfor lot du HMS holde på?",
                "Proxmiozz ser ned på politimerket. «Fordi jeg var feig, greit? Jeg tenkte at hvis HMS fikk kontrollere kaoset, slapp resten av oss å ta kampen. Jeg så inspeksjoner gå for langt og lot det skje. Jeg skrev heller ikke alle avvikene. Det betyr ikke at jeg drepte ham, men det betyr at du ikke skal stole blindt på meg.»",
                "Be ham forklare rakettene",
                "Han trekker på skuldrene, men smilet forsvinner. «Ja, jeg sendte rakettene. Jeg var forbanna etter enda en inspeksjon, og jeg ville at han skulle skjønne hvor lei folk var. Det var dumt, og jeg prøver ikke å pynte på det. Men rakettene viser ikke hvem som var i fjerde etasje. Sjekk heller papirene mine – også de jeg helst skulle sluppet å vise deg.»");
            case "nerdomega" -> addInterrogationChoice(
                dialogs, main, displayName, npcId, "hms_logg", "method",
                "Krev rådata: Ikke flere teorier",
                "NerdOmega slår pekefingeren i bordet. «Greit. Rålinjen viser en konto og en registrering, ikke et jævla ansikt. Jeg har brukt altfor mye tid på å koble punkter som kanskje ikke hører sammen. Men den linja er ikke verdiløs. Finn en uavhengig kilde, så kan vi begynne å skille fakta fra alt det forbanna røyksløret.»",
                "Be ham vise backupkopien",
                "Han drar en mappe ut fra under bordet. «Denne kopien er eldre enn den siste oppryddingen. En linje ser annerledes ut her, men jeg kan ikke bevise hvem som endret den eller hvorfor. Jeg holdt den skjult fordi jeg visste at noen kom til å kalle det konspirasjon. Nå får du se den. Ikke spre den som en tilståelse.»");
            case "lfpsas" -> addInterrogationChoice(
                dialogs, main, displayName, npcId, "vitne_notat", "trust",
                "Berolig henne før du spør videre",
                "LFPSAS puster litt lettere. «Takk. Jeg vil ikke at noen skal bli anklaget på grunn av noe jeg ikke faktisk så. Jeg hørte en metallport smelle ved servicegangen etter at jeg hadde sett lyset. Jeg vet ikke hvem det var, men kanskje det hjelper dere å undersøke ruten.»",
                "Spør hvorfor hun ikke sa fra med en gang",
                "Hun trekker jakka tettere rundt seg. «Fordi jeg var redd for å bli dratt inn i enda en inspeksjon. HMS kunne få en til å føle seg skyldig bare ved å stille spørsmål. Jeg skulle ønske jeg hadde sagt fra tidligere. Jeg så ikke ansiktet, og det kommer jeg ikke til å late som.»");
            case "xapham" -> addInterrogationChoice(
                dialogs, main, displayName, npcId, "skisse", "audit",
                "Krev originalfila og versjonshistorikken",
                "Xapham åpner to versjoner side om side. «Originalen har bare blyantskissen. Den røde ruta kom inn i en senere versjon. Jeg kan vise at filene er forskjellige, men ikke hvem som satt ved maskinen da endringen ble gjort. Jeg skulle ha låst ned originalen med en gang.»",
                "Konfronter ham med flyttingen av pakken",
                "Han gnir seg over panna. «Jeg flyttet den. Jeg fikk beskjed gjennom en intern kanal og stolte på at den var godkjent. Jeg sjekket ikke avsenderen ordentlig, og jeg krevde ingen signatur. Det er min feil. Men jeg åpnet aldri pakken, og jeg vet fortsatt ikke hvem som tok imot den.»");
            case "hms" -> {
                addInterrogationChoice(
                    dialogs, main, displayName, npcId, "melding", "defence",
                    "Konfronter ham med motsetningene i loggene",
                    "RockThatClock lar blikket hvile på loggutskriften litt for lenge. «Jeg hadde tilgang, ja. Det har aldri vært noen hemmelighet. Men tilgang er ikke det samme som handling, og en konto er ikke et ansikt. Finn ut hvem som hadde nøkkelen, hvem som kunne komme inn i etasjen, og hvem som hadde noe å tjene på at klokken viste feil. Ikke la meg slippe unna kontrollen – men ikke la meg bli dømt på tilgang alene heller.»",
                    "La ham forklare hvorfor inspeksjonene gikk så langt",
                    "Han ser bort et øyeblikk. «Jeg mente at jeg beskyttet serveren. Noen ganger lot jeg inspeksjoner vare altfor lenge, og jeg skjønner at det kunne føles som tortur når folk bare ville spille. Jeg burde ha satt tydeligere grenser. Men jeg ønsket faktisk at serveren skulle være et bra sted, også for dem som var uenige med meg.»");
                addInterrogationChoice(
                    dialogs, main, displayName, npcId, "operator_ledger", "operator",
                    "Spør rolig hvorfor nøkkelen fortsatt var aktiv",
                    "RockThatClock ser på nøkkelnummeret. «Jeg trodde den var sperret etter overføringen.» Han stanser. «Jeg mener – den skulle vært sperret. Det er nettopp derfor gamle protokoller må kontrolleres. Men du vet ikke hvem som brukte den sist, og du vet ikke hvem som godkjente endringen.» Han skyver boka tilbake, men lar en finger bli liggende på siden med R.K.",
                    "Konfronter ham med navnefragmentet",
                    "Når du nevner «Rock…Clock», blir han helt stille. «Det fragmentet kan passe med flere navn.» Han svarer for fort, før han ser ned på den avrevne kanten. «Xapham hadde tilgang til filene. Han kunne ha endret en eksport.» Så retter han på seg. «Det er en mulighet. Ikke et bevis.»"); 
            }
            default -> { }
        }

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
            case "proximozz" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "cell_report",
                    "Jeg fant avhørsnotatet fra cellene.", "Proxmiozz banner lavt. «Faen. Denne saken ble lukket uten at brikka ble levert inn. Det var en administrativ snarvei, og jeg lot det passere. Det betyr at noen kan ha hatt tilgang lenger enn vi trodde.»", "cell_report");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "museum_catalog",
                    "Jeg fant R.K.-katalogen på militærmuseet.", "Proxmiozz nikker. «R.K. er en gammel operatørkode, ikke et jævla navn. Flere kunne bruke den. Vi må følge nøkkelen, ikke arrestere alfabetet.»", "museum_catalog");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "brewery_ledger",
                    "Jeg fant fraktboken i bryggerikjelleren.", "Proxmiozz blir stille. «Betalingen kom før Xapham flyttet kassa. Noen hadde planlagt transporten. Det betyr ikke at jeg bestilte den.»", "brewery_ledger");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vaktliste",
                    "Jeg fant vaktlisten.", "Proxmiozz legger kopien ved siden av originalen. Han peker på endringen i adgangsperioden. «Dette er ikke en skrivefeil. Noen har endret kopien etter at den ble skrevet ut. Men det forteller oss ikke hvem som gjorde det. Nå må vi se om loggen viser at noen faktisk var i fjerde etasje.»",
                    "konfronter_vaktliste");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "sjopiratskip_manifest",
                    "Jeg fant manifestet fra sjørøverskipet.", "Proxmiozz legger manifestet ved siden av leveringskvitteringen. «17,4 kilo og den samme blå tauenden. Det er sannsynligvis samme kasse. Men mottakerfeltet er skåret bort, og NORDLYS-17 er bare en referanse. Nå må vi finne ut hvem som betalte for å holde den utenfor systemet. Casinoet fører sine egne bøker. Ta dette til NerdOmega når du har funnet regnskapssiden.»",
                    "konfronter_sjopiratskip_manifest");
            }
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "lab_samples",
                    "Jeg fant laboratoriets sammenligningsark.", "NerdOmega peker på arket. «Tråd, symbol og tid. Tre tester, samme jævla mønster. Det er ikke et ansikt, men det er mer enn en magefølelse.»", "lab_samples");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "pub_note",
                    "Jeg fant notatet fra puben.", "NerdOmega ser ned i koppen. «Ja, jeg advarte HMS. Jeg sa at han ikke skulle gå alene gjennom servicegangen før vi hadde kontroll på nøkkelsporet. Jeg burde ha fortalt dere det før.»", "pub_note");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "xmas_symbol",
                    "Jeg fant symbolkortet i XMAS-lobbyen.", "NerdOmega snur kortet. «Samme tre streker. Merket er eldre enn overføringen.»", "xmas_symbol");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "classic_token",
                    "Jeg fant operatørkortet i CLASSIC-lobbyen.", "NerdOmega sammenligner serienummeret. «Samme legacy-nøkkel. Men det er nøkkelen vi følger – ikke et menneske.»", "classic_token");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "NerdOmega leser linjen to ganger og slår opp i notatene sine. «Der er den jævla registreringen. HMS ba meg finne akkurat denne. Systemtiden er ikke nødvendigvis hendelsestiden, men den viser at noe ble registrert i fjerde etasje. Nå må vi finne ut hva han prøvde å skjule.»",
                    "konfronter_logg");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "analyse",
                    "Jeg fant analysen din.", "NerdOmega skyver stolen bakover. «Jeg har to tidslinjer, og begge gjør meg forbanna. Vi trenger vitnet før noen bestemmer seg for at dette bare er enda en av konspirasjonene mine. Få LFPSAS til å bekrefte hva hun faktisk så.»",
                    "konfronter_analyse");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "casino_regnskap",
                    "Jeg fant regnskapssiden fra casinoet.", "NerdOmega sammenligner postene og trekker en strek mellom dem. «To delbetalinger, samme referanse. Vent ... HMS skrev NORDLYS-17 i vedlikeholdsloggen også. Han ba meg kontrollere en avvikspost før juleavslutningen, men sa aldri hva han mistenkte. Han må ha fulgt denne lasten. Det kan forklare hvorfor noen ville stoppe undersøkelsen, men det forteller oss ikke hvem morderen er. R.K. er fremdeles bare en forkortelse.»",
                    "konfronter_casino_regnskap");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "clockwork_note",
                    "Jeg fant kalibreringslappen bak veggklokken.", "NerdOmega legger lappen ved siden av vedlikeholdsloggen. «Tre korte streker. Samme merke som i margen her. Og se på kretsen: komparator, tre ticks, lampe. Noen kunne stoppe veggklokken uten å stoppe serverloggen. Men det forteller oss bare hvordan det kunne gjøres – ikke hvem som gjorde det.»",
                    "konfronter_clockwork_note");
            }
            case "lfpsas" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vitne_notat",
                    "Jeg fant vitnenotatet.", "LFPSAS kjenner igjen håndskriften. «Det er mitt. Jeg så lyset og en skikkelse ved servicegangen. Jeg så ikke ansiktet, og jeg vil ikke at noen skal late som jeg gjorde det. Jeg håper bare vi kan finne ut av dette uten at alle blir uvenner.»",
                    "konfronter_notat");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "inventar",
                    "Jeg fant inventarlisten.", "LFPSAS sammenligner numrene. «Denne brikken er ført tilbake uten signatur, og nummeret dukker opp igjen i kopien. Jeg forstår ikke alt det tekniske, men det ser ikke riktig ut. Kanskje Xapham kan forklare hva det betyr.»",
                    "konfronter_inventar");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "julebjelle_1",
                    "Jeg fant den første julebjellen.", "LFPSAS smiler bredt. «Å, den lille bjellen! Tusen takk. Men da må de to andre være der ute også. Jeg håper ikke snøen har dekket dem helt.»",
                    "julebjelle_1");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "julebjelle_2",
                    "Jeg fant den andre julebjellen.", "«To av tre!» LFPSAS klapper i hendene. «Nå mangler bare den siste. Jeg tror den lille bjellen satt fast i granbaret ved det store treet.»",
                    "julebjelle_2");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "julebjelle_3",
                    "Jeg fant den siste julebjellen.", "LFPSAS blir oppriktig glad. «Du fant alle sammen! Nå kan jeg endelig henge opp julelenken. Vent litt – jeg har bakt noen pepperkaker til deg. De er litt skjeve, men veldig gode!»",
                    "julebjelle_3");
            }
            case "xapham" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "reactor_report",
                    "Jeg fant strøm- og heisrapporten.", "Xapham leser rapporten. «Strømfallet var kort. Reaktorsikkerheten holdt. Veggklokka og heisen kan ha blitt påvirket, men rapporten identifiserer ingen.»", "reactor_report");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "skisse",
                    "Jeg fant skissen.", "Xapham peker på den røde linjen. «Den der tegnet jeg ikke. Jeg har sammenlignet med den lagrede originalen – den røde ruta er lagt til etterpå. Den viser en mulig vei fra varemottaket gjennom servicegangen. Jeg kan sjekke filhistorikken, men jeg trenger et tidsrom.»",
                    "konfronter_skisse");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "Xapham åpner notatene sine. «Dette er pakken jeg flyttet. Det finnes ingen vanlig mottakskvittering. Jeg burde ha stoppet og krevd en bestilling, men jeg stolte på beskjeden. Det gjør jeg ikke igjen.»",
                    "konfronter_leveranse");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "operator_ledger",
                    "Jeg fant den gamle operatørprotokollen.", "RockThatClock leser siden uten å bla. Han kjenner straks igjen nøkkelidentifikatoren, men lar som om det er en gammel systemrest. «De gamle profilene ble flyttet rundt under oppgraderingen. En nøkkel kan være delt, eller et navn kan være endret. Det er ikke bevis for at én person var to.» Han legger boken ned med litt for stor forsiktighet. «Hvor fant du denne?»",
                    "konfronter_operator_ledger");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.", "RockThatClock leser meldingen og blir alvorlig. «Den advarer om klokkeslett, ikke om at noen har misbrukt adminrettighetene. Jeg skjønner at folk blander det sammen når de allerede er sinte på meg. Men vi må undersøke hva meldingen faktisk sier.»",
                    "konfronter_melding");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "RockThatClock peker på registreringsfeltet. «Dette er når systemet lagret linjen, ikke nødvendigvis når noen sto i rommet. Jeg har prøvd å forklare den forskjellen lenge. Det betyr ikke at jeg har redigert loggen.»",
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
                "Han legger kopien ved siden av originalen og blir stille. «Den er endret etter utskrift. HMS krevde at alle andre fulgte reglene, men hans egne spor var tydeligvis ikke like ryddige.»";
            case "nerdomega:hms_logg" ->
                "Han griper arket med begge hender. «Der! Den jævla registreringen! HMS ba meg finne akkurat denne. Se på tidsstempelet. Det er tidspunktet systemet skrev linja, ikke nødvendigvis da noen sto der. Hvis vi blander de to, får vi en pen tidslinje som er fullstendig forbanna ubrukelig.»";
            case "nerdomega:analyse" ->
                "Han sprer arkene utover bordet. «Jeg har ikke blitt gal! To tidslinjer, to muligheter. Jeg trenger vitnet før noen kommer og sier at dette bare er enda en av NerdOmegas konspirasjoner.»";
            case "lfpsas:vitne_notat" ->
                "Hun stryker forsiktig over papiret. «Det er mitt notat. Jeg skulle ønske jeg hadde sagt fra med en gang. Jeg så ikke ansiktet, men jeg vet at noen var der.»";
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
                "RockThatClock legger hånden over nøkkelnummeret. «Dette er en gammel nøkkel fra systemovergangen. Slike nøkler ble beholdt mens profilene ble flyttet. Ikke bland et visningsnavn med en person.» Han lukker boken rolig, men blir sittende med hånden på omslaget. «Hvor mange andre har sett den? Og har noen tatt kopi av siden?»";
            case "hms:melding" ->
                "RockThatClock leser meldingen to ganger. «Jeg skjønner hvorfor folk tolker dette som en anklage. Men den advarer om klokkeslett, ikke om admin abuse. Vi må holde oss til det den faktisk sier.»";
            case "hms:hms_logg" ->
                "Han peker på tidsstempelet. «Dette er når systemet skrev linjen. Jeg har sagt det før: en logg er ikke et øye som ser alt. Men det betyr ikke at jeg manipulerte den.»";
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
                "Gå tilbake til Proxmiozz på politistasjonen. Vis ham kvitteringen og spør hva patruljen fant ved sjørøverskipet.";
            case "proximozz:sjopiratskip_manifest" ->
                "Undersøk casinoet i sentrum. Let etter en løs side fra den interne kassaboken med referansen NORDLYS-17. Ta den med til NerdOmega.";
            case "nerdomega:casino_regnskap" ->
                "Finn kalibreringslappen bak veggklokken i fjerde etasje og ta den med til NerdOmega.";
            case "nerdomega:clockwork_note" ->
                "Finn den gamle operatørprotokollen i det låste tekniske rommet ved fjerde etasje. Sammenlign nøkkelidentifikatoren med HMS sin logg, og ta boken med til RockThatClock.";
            case "hms:operator_ledger" ->
                "Før du går: åpne hovedmenyen igjen og spør RockThatClock om den gamle nøkkelen eller konfronter ham med navnefragmentet. Han har mer å si enn han først innrømmer. Gå deretter til politistasjonens arkiv og finn den avbrutte meldingen.";
            case "hms:melding" ->
                "Vis også vedlikeholdsloggen til RockThatClock i fjerde etasje på HMS HQ.";
            case "hms:hms_logg" ->
                "Nå begynner den utvidede delen: finn avhørsnotatet i fengselscellene i første etasje på politistasjonen, og ta det med til Proxmiozz.";
            case "proximozz:cell_report" -> "Gå til NerdOmegas lab og finn sammenligningsarket fra de tre teststasjonene.";
            case "nerdomega:lab_samples" -> "Ta heisen ned til Xaphams kontrollrom ved reaktoren og finn strøm- og heisrapporten.";
            case "xapham:reactor_report" -> "Undersøk Proxmiozz Militærmuseum og finn katalogsiden over gamle operatørmerker.";
            case "proximozz:museum_catalog" -> "Bruk jetpack for å komme ned i kjelleren på Proxmiozz bryggeri. Finn fraktboken.";
            case "proximozz:brewery_ledger" -> "Gå til NerdOmegas pub og finn notatet han skrev til HMS før hendelsen.";
            case "nerdomega:pub_note" -> "Besøk BlockParty XMAS-lobbyen og finn symbolkortet blant juledekorasjonene.";
            case "nerdomega:xmas_symbol" -> "Åpne BlockParty med /bp og gå til CLASSIC-lobbyen. Hent operatørkortet fra item frame og ta det med tilbake. Ikke start en match. Hvis lobbyen tvinger deg inn i en kamp eller du ikke får tatt kortet med ut, finn reservekopien i NerdOmegas lab.";
            case "nerdomega:classic_token" -> "Den utvidede etterforskningen er komplett. Bruk /jul sak og lever en begrunnet teori med /jul teori <navn> <begrunnelse>.";
            case "lfpsas:julebjelle_1" ->
                "Se etter den andre bjellen ved lyslykten i LFPSAS sin hage.";
            case "lfpsas:julebjelle_2" ->
                "Den siste bjellen ligger ved det store grantreet i hagen.";
            case "lfpsas:julebjelle_3" ->
                "Lever alle tre bjellene tilbake til LFPSAS for juleoverraskelsen.";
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

    /**
     * Adds a one-time branch to an NPC conversation. The branch is unlocked only after
     * the player has presented the relevant clue. Both options share a choice key, so
     * selecting either one permanently hides the alternative for that player's case file.
     */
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
