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
    private static final ResourceLocation CHAPTER_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "chapter_unlocked");
    private static final ResourceLocation QUESTION_TOPIC_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "question_topic_unlocked");
    private static final ResourceLocation PRESENTABLE_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_can_be_presented");
    private static final ResourceLocation PRESENTED_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_already_presented");
    private static final ResourceLocation RECORD_EVIDENCE_DELIVERY_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_evidence_delivery");
    private static final ResourceLocation START_SCENE_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "start_scene");
    private static final ResourceLocation SCENE_WAYPOINT_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "scene_waypoint_available");
    private static final ResourceLocation INVESTIGATION_COMPLETE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "investigation_complete");
    private static final ResourceLocation START_FINALE_CHAT_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "start_finale_chat");
    private static final ResourceLocation START_QUESTION_CHAT_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "start_question_chat");
    private static final ResourceLocation REPLAY_EVIDENCE_CHAT_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "replay_evidence_chat");

    private EasyNpcIntegration() {}

    public static void register() {
        ConditionRegistry.register(INVESTIGATION_COMPLETE_CONDITION,
            (condition, player, npcContext) -> player != null && isInvestigationComplete(player));
        ConditionRegistry.register(JUL_ACTIVE_CONDITION,
            (condition, player, npcContext) -> JulModeService.isActive(player));
        ConditionRegistry.register(CHAPTER_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && isNpcUnlocked(player, condition.customData()));
        ConditionRegistry.register(QUESTION_TOPIC_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] topic = condition.customData().split(":", 2);
            if (topic.length != 2) return false;
            try {
                return isQuestionUnlocked(player, topic[0], Integer.parseInt(topic[1]));
            } catch (NumberFormatException ignored) {
                return false;
            }
        });
        ConditionRegistry.register(PRESENTABLE_EVIDENCE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            if (pair.length != 2) return false;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return JulModeService.isActive(player)
                && isNpcUnlocked(player, pair[0])
                && data.hasEvidence(player, pair[1])
                && !data.hasEvidenceDelivery(player, pair[0], pair[1]);
        });
        ConditionRegistry.register(PRESENTED_EVIDENCE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            return JulModeService.isActive(player) && pair.length == 2
                && isNpcUnlocked(player, pair[0])
                && MysterySavedData.get(player.serverLevel()).hasEvidenceDelivery(player, pair[0], pair[1]);
        });
        ConditionRegistry.register(SCENE_WAYPOINT_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            MysterySavedData.SceneWaypoint waypoint = data.sceneWaypoint(condition.customData());
            String dimension = player.serverLevel().dimension().location().toString();
            boolean hasPath = NPCSceneService.hasPathForScene(data, condition.customData(), dimension);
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
        ActionRegistry.register(START_QUESTION_CHAT_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.size() < 3) return;
            String npcId = arguments.get(0);
            int topicIndex;
            try {
                topicIndex = Integer.parseInt(arguments.get(1));
            } catch (NumberFormatException ignored) {
                return;
            }
            MysteryChatSceneService.startQuestion(player, npcId, topicIndex, arguments.get(2));
        });
        ActionRegistry.register(REPLAY_EVIDENCE_CHAT_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && arguments.size() >= 2) {
                MysteryChatSceneService.startEvidenceReaction(player, arguments.get(0), arguments.get(1));
            }
        });
        ActionRegistry.register(RECORD_EVIDENCE_DELIVERY_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.size() < 2) return;
            if (!JulModeService.isActive(player)) {
                player.displayClientMessage(Component.literal(
                    "§7Start etterforskningen med /jul før du leverer dokumenter."), true);
                return;
            }
            String npcId = arguments.get(0);
            String evidenceId = arguments.get(1);
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            String expectedRecipient = EvidenceCatalog.recipientNpcId(evidenceId).orElse(null);
            if (expectedRecipient == null || !expectedRecipient.equals(npcId)) {
                player.displayClientMessage(Component.literal(
                    "§7Dette dokumentet hører ikke hjemme hos denne personen."), true);
                return;
            }
            if (!isNpcUnlocked(player, npcId)) {
                player.displayClientMessage(Component.literal(
                    "§7Denne personen er ikke en del av etterforskningen ennå."), true);
                return;
            }
            if (!data.hasEvidence(player, evidenceId)) {
                player.displayClientMessage(Component.literal(
                    "§7Du har ikke dette dokumentet i etterforskningsmappen din."), true);
                return;
            }
            int previousChapter = chapterFor(player);
            boolean firstPresentation = data.recordEvidenceDelivery(player, npcId, evidenceId);
            if (!firstPresentation) {
                player.displayClientMessage(Component.literal(
                    "§7Dokumentet er allerede levert. Åpne dokumentlisten for å spille av reaksjonen igjen."), true);
                ObjectiveHudService.showNow(player);
                return;
            }
            // Close the menu and deliver the full NPC reaction as timed chat messages.
            notifyChapterAdvance(player, previousChapter);
            VirtualEvidenceService.sync(player, true);
            MysteryChatSceneService.startEvidenceReaction(player, npcId, evidenceId);
        });
        EasyNPCEventRegistry.registerEntityLifecycleListener(new EntityLifecycleListener() {
            @Override
            public void onNPCSpawned(EasyNPC<?> easyNPC) {
                if (easyNPC.getEntity().getTags().contains(NPC_TAG)
                    || easyNPC.getEntity().getTags().contains(PROP_TAG)) {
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
                    + "Gamle mysteriedialoger er erstattet med den aktive historien. Figurene er skjult uten aktiv /jul-modus."), false);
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
        boolean sceneryCorpse = easyNPC.getEntity().getTags().contains("hmns_jul_dead_hms");
        boolean sceneryProp = easyNPC.getEntity().getTags().contains(PROP_TAG) || sceneryCorpse;
        if (easyNPC.getEntity() instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(sceneryProp);
        easyNPC.getEntity().setSilent(sceneryProp);
        easyNPC.getEntity().setCustomNameVisible(true);
        if (sceneryCorpse) {
            ModelPoseAPI.setVanillaPose(easyNPC, net.minecraft.world.entity.Pose.SLEEPING);
        }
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
            // Remove conditions owned by older versions of this mod before rebuilding the
            // canonical visibility rules. This prevents retired mystery branches from hiding
            // an NPC or prop after an upgrade.
            conditions.removeIf(entry -> entry.customConditionId() != null
                && HMNsJulekalender.MOD_ID.equals(entry.customConditionId().getNamespace()));
            conditions.add(new ConditionDataEntry(JUL_ACTIVE_CONDITION));
            if (!sceneryProp) {
                String npcKey = npcKey(easyNPC.getEntity().getName().getString());
                if (npcKey != null) {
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

    /** Retained for compatibility; story chapters are no longer calendar-gated. */
    public static boolean waitingForNextEpisode(ServerPlayer player) {
        return false;
    }

    public static String episodeTitle(int episode) {
        // These six progress chapters mirror storyChapterFor(): chapter 1 includes
        // both the crime-scene log and the buried complaint; the dramatic story has
        // seven acts, but the game deliberately groups acts 1–2 into one checkpoint.
        return switch (episode) {
            case 1 -> "Åstedet og den begravde klagen";
            case 2 -> "Vitnet i snøen";
            case 3 -> "Den røde ruten og pakken";
            case 4 -> "Manifestet fra sjørøverskipet";
            case 5 -> "Pengene og den falske tiden";
            case 6 -> "Den gamle nøkkelen og konfrontasjonen";
            default -> "Den siste forklaringen";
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
            return surfaceObjective + " §6Når du er nær riktig punkt, vises en midlertidig beviskasse over funnstedet. "
                + "Den er bare synlig i /jul. Høyreklikk beviskassen for å hente dokumentet.";
        }
        String location = EvidenceCatalog.get(evidenceId)
            .map(EvidenceCatalog.Evidence::location).orElse("området");
        return surfaceObjective + " §6Beviset er gravd ned ved " + location
            + ". Finn dekkblokken og grav akkurat denne blokken opp med spade. "
            + "En beviskasse vises i hullet bare for deg. Høyreklikk den for å hente dokumentet.";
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

    /**
     * Short, single-line objective for Minecraft's action bar above the hotbar.
     * Detailed directions remain available through /jul luke and /jul koordinater.
     */
    public static String objectiveHudFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return "";
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        if (isInvestigationComplete(player) && d.isFinaleRevealed())
            return "Les saken · /jul sak";
        if (!d.hasEvidence(player, "hms_logg")) return "Finn loggen · HMS HQ, 4. etg.";
        if (!d.hasEvidenceDelivery(player, "nerdomega", "hms_logg")) return "Vis loggen · NerdOmega, basen";
        if (!d.hasEvidence(player, "cell_report")) return "Finn klagen · Proxmiozz, celle 2";
        if (!d.hasEvidenceDelivery(player, "proximozz", "cell_report")) return "Vis klage · Proxmiozz, stasjon";
        if (!d.hasEvidence(player, "vitne_notat")) return "Finn notatet · LFPSAS, snøstien";
        if (!d.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")) return "Vis notatet · LFPSAS, huset";
        if (!d.hasEvidenceConnection(player, "hms_logg", "vitne_notat")) return "Sammenlign · NerdOmega, basen";
        if (!d.hasEvidence(player, "skisse")) return "Finn skissen · Xapham, basen";
        if (!d.hasEvidenceDelivery(player, "xapham", "skisse")) return "Vis skissen · Xapham, basen";
        if (!d.hasEvidence(player, "leveranse")) return "Finn kvittering · HMS HQ, mottak";
        if (!d.hasEvidenceDelivery(player, "xapham", "leveranse")) return "Vis kvittering · Xapham, basen";
        if (!d.hasEvidence(player, "sjopiratskip_manifest")) return "Finn manifest · Proxmiozz, skip";
        if (!d.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")) return "Vis manifest · Proxmiozz, HQ";
        if (!d.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest")) return "Sammenlign · Xapham, basen";
        if (!d.hasEvidence(player, "casino_regnskap")) return "Regnskap · NerdOmega, casino";
        if (!d.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")) return "Vis regnskap · NerdOmega, basen";
        if (!d.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap")) return "Sammenlign · NerdOmega, basen";
        if (!d.hasEvidence(player, "clockwork_note")) return "Finn lappen · HMS HQ, kjelleren";
        if (!d.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")) return "Vis lappen · NerdOmega, basen";
        if (!d.hasEvidenceConnection(player, "hms_logg", "clockwork_note")) return "Sammenlign · NerdOmega, basen";
        if (!d.hasEvidence(player, "operator_ledger")) return "Finn protokoll · RTC, tech-rom";
        if (!d.hasEvidenceDelivery(player, "hms", "operator_ledger")) return "Møt RockThatClock · tech-rommet";
        if (!d.hasEvidenceConnection(player, "clockwork_note", "operator_ledger")) return "Sammenlign · RockThatClock, HQ";
        if (!d.hasEvidence(player, "melding")) return "Finn melding · Proxmiozz, arkiv";
        if (!d.hasEvidenceDelivery(player, "hms", "melding")) return "Vis melding · RockThatClock, HQ";
        if (isInvestigationComplete(player)) return "Møt RockThatClock · HMS HQ";
        return "Sjekk spor · NerdOmega, basen";
    }

    /** Returns the optional interrogation outcomes recorded by this player's own case file. */
    

    

    /** Returns the names of required story NPCs that have been explicitly bound in loaded worlds. */
    public static Set<String> boundStoryNpcNames(Iterable<net.minecraft.server.level.ServerLevel> levels) {
        Set<String> found = new HashSet<>();
        for (net.minecraft.server.level.ServerLevel level : levels) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof EasyNPC<?> easyNPC) || !entity.getTags().contains(NPC_TAG)
                    || entity.getTags().contains("hmns_jul_dead_hms")) continue;
                // A bound conversation NPC must support both the dialog tree and visibility rules.
                if (easyNPC.getEasyNPCDialogData() == null
                    || easyNPC.getEasyNPCDisplayAttributeData() == null) continue;
                String key = npcKey(entity.getName().getString());
                if (key != null) found.add(key);
            }
        }
        return Set.copyOf(found);
    }

    /** Returns true when the required HMS decoy figure has been bound in a loaded world. */
    public static boolean hasBoundHmsBody(Iterable<net.minecraft.server.level.ServerLevel> levels) {
        for (net.minecraft.server.level.ServerLevel level : levels) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof EasyNPC<?> easyNPC
                    && entity.getTags().contains("hmns_jul_dead_hms")
                    && easyNPC.getEasyNPCDisplayAttributeData() != null) {
                    return true;
                }
            }
        }
        return false;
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

    public static boolean isNpcUnlocked(ServerPlayer player, String npcId) {
        if (player == null || !JulModeService.isActive(player)) return false;
        int chapter = chapterFor(player);
        // chapterFor() returns the chapter whose requirements are still in progress.
        // NPCs therefore unlock at the START of the chapter that needs them.
        return switch (npcId) {
            case "proximozz", "nerdomega" -> chapter >= 1;
            case "lfpsas" -> chapter >= 2;
            case "xapham" -> chapter >= 3;
            case "hms" -> chapter >= 6;
            default -> false;
        };
    }

    /**
     * Question topics are gated by the discoveries that make them meaningful.
     * A chapter unlock alone must never expose explanations for clues the player
     * has not found yet. Keep these rules in one place for both menu visibility
     * and the server-side action guard.
     */
    public static boolean isQuestionUnlocked(ServerPlayer player, String npcId, int topicIndex) {
        if (player == null || !JulModeService.isActive(player) || !isNpcUnlocked(player, npcId)) return false;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        return switch (npcId + ":" + topicIndex) {
            case "proximozz:0", "proximozz:2" ->
                data.hasEvidence(player, "cell_report");
            case "proximozz:1" ->
                data.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap");
            case "nerdomega:0" ->
                data.hasEvidence(player, "hms_logg")
                    && data.hasEvidence(player, "cell_report")
                    && data.hasEvidence(player, "sjopiratskip_manifest");
            case "nerdomega:1" ->
                data.hasEvidenceDelivery(player, "proximozz", "cell_report");
            case "nerdomega:2" ->
                data.hasEvidence(player, "sjopiratskip_manifest")
                    && data.hasEvidence(player, "casino_regnskap")
                    && data.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap");
            case "lfpsas:0", "lfpsas:1" ->
                data.hasEvidence(player, "vitne_notat");
            case "xapham:0" ->
                data.hasEvidence(player, "leveranse");
            case "xapham:1" ->
                data.hasEvidence(player, "skisse");
            case "hms:0" ->
                data.hasEvidenceDelivery(player, "proximozz", "cell_report");
            case "hms:1" ->
                data.hasEvidence(player, "operator_ledger");
            default -> false;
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
            "§6JULEMYSTERIET §8» §fDetaljer: §e/jul luke §8| §fSøkepunkt: §e/jul koordinater"),
            false);
        ObjectiveHudService.showNow(player);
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
        if (dialogData == null) return;

        String name = easyNPC.getEntity().getName().getString();
        // The five story NPCs are fully owned by this investigation. Always replace
        // any previous dialogue tree so no retired mystery text survives an upgrade.
        if (npcKey(name) != null) {
            dialogData.setDialogDataSet(createConversation(name));
        }
    }

    /**
     * Creates the canonical conversation tree for one of the five story NPCs.
     * Binding a story NPC deliberately replaces its previous dialog tree so no retired
     * mystery branches or old finale text can survive a story update.
     */
    private static DialogDataSet createConversation(String displayName) {
        String normalized = displayName.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        String npcId;
        String[] topics;

        if (normalized.contains("proxmiozz")) {
            npcId = "proximozz";
            topics = new String[] {
                "Hvorfor ble klagen fra celle to lukket?",
                "Hva skjedde med rakettene?",
                "Hva vet du om nøkkel 04-17?"
            };
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            topics = new String[] {
                "Hva er fakta, og hva er teoriene dine?",
                "Hvorfor stolte du ikke på HMS?",
                "Hva betyr NORDLYS-17?"
            };
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            topics = new String[] {
                "Hva så du den kvelden?",
                "Hvor sikker er du på tidspunktet?"
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            topics = new String[] {
                "Hvorfor flyttet du pakken?",
                "Hvem endret skissen?"
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            topics = new String[] {
                "Hvorfor forsvarer du HMS sine inspeksjoner?",
                "Hva vet du om nøkkel 04-17?"
            };
        } else {
            npcId = "vitne";
            topics = new String[] {"Hva vet du?"};
        }

        String sceneId = switch (npcId) {
            case "proximozz" -> "proxmiozz_office";
            case "nerdomega" -> "nerdomega_bunker";
            case "lfpsas" -> "lfpsas_garden";
            case "xapham" -> "xapham_serverroom";
            case "hms" -> "rockthatclock_fourth_floor";
            default -> null;
        };
        String openingText = "Still et spørsmål eller legg fram et dokument.";
        DialogDataSet dialogs = new DialogDataSet();
        DialogDataEntry main = createDialogEntry("default", displayName, openingText);
        DialogDataEntry evidenceMenu = createDialogEntry(
            "jul_evidence", displayName,
            "Velg dokumentet du vil legge fram.");

        main.setDialogButton(openDialogButton("Jeg vil stille et spørsmål", "jul_questions_1"));
        main.setDialogButton(openDialogButton("Jeg har et dokument eller et nytt spor", "jul_evidence"));

        if (sceneId != null) {
            ActionDataSet followActions = new ActionDataSet();
            followActions.add(new ActionDataEntry(ActionDataType.CUSTOM, START_SCENE_ACTION + " " + sceneId));
            followActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
            DialogButtonEntry followButton = new DialogButtonEntry(
                "Følg meg", "jul_follow_scene_" + sceneId, followActions);
            followButton = followButton.withConditions(Set.of(
                new ConditionDataEntry(SCENE_WAYPOINT_CONDITION).withCustomData(sceneId)));
            main.setDialogButton(followButton);
        }
        if ("hms".equals(npcId)) {
            ActionDataSet finaleActions = new ActionDataSet();
            finaleActions.add(new ActionDataEntry(ActionDataType.CUSTOM, START_FINALE_CHAT_ACTION.toString()));
            finaleActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
            DialogButtonEntry finaleButton = new DialogButtonEntry(
                "Konfronter RockThatClock",
                "jul_start_finale", finaleActions);
            finaleButton = finaleButton.withConditions(Set.of(
                new ConditionDataEntry(INVESTIGATION_COMPLETE_CONDITION)));
            main.setDialogButton(finaleButton);
        }
        main.setDialogButton(new DialogButtonEntry("Avslutt", DialogButtonType.CLOSE));
        evidenceMenu.setDialogButton(openDialogButton("Tilbake til hovedmenyen", "default"));
        evidenceMenu.setDialogButton(new DialogButtonEntry("Avslutt", DialogButtonType.CLOSE));

        switch (npcId) {
            case "proximozz" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "cell_report",
                    "Jeg fant klagen fra celle to.");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "sjopiratskip_manifest",
                    "Jeg fant manifestet fra sjørøverskipet.");
            }
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "casino_regnskap",
                    "Jeg fant regnskapssiden fra casinoet.");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "clockwork_note",
                    "Jeg fant kalibreringslappen bak veggklokken.");
            }
            case "lfpsas" -> addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vitne_notat",
                "Jeg fant vitnenotatet ditt.");
            case "xapham" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "skisse",
                    "Jeg fant skissen av servicegangen.");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "operator_ledger",
                    "Jeg fant operatørprotokollen.");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.");
            }
            default -> { }
        }

        DialogDataEntry questionMenu = createDialogEntry(
            "jul_questions_1", displayName, "Velg et spørsmål. Svaret kommer i chat.");
        for (int i = 0; i < topics.length; i++) {
            String interviewId = "mystery_v2_" + npcId + "_topic_" + i;
            ActionDataSet questionActions = new ActionDataSet();
            questionActions.add(new ActionDataEntry(
                ActionDataType.CUSTOM,
                START_QUESTION_CHAT_ACTION + " " + npcId + " " + i + " " + interviewId));
            questionActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
            DialogButtonEntry questionButton = new DialogButtonEntry(
                topics[i], "jul_ask_" + npcId + "_" + i, questionActions);
            questionButton = questionButton.withConditions(Set.of(
                new ConditionDataEntry(QUESTION_TOPIC_CONDITION).withCustomData(npcId + ":" + i)));
            questionMenu.setDialogButton(questionButton);
        }
        questionMenu.setDialogButton(openDialogButton("Tilbake til hovedmenyen", "default"));
        questionMenu.setDialogButton(new DialogButtonEntry("Avslutt", DialogButtonType.CLOSE));
        dialogs.addDialog(questionMenu);
        dialogs.addDialog(evidenceMenu);
        dialogs.addDialog(main);
        return dialogs;
    }

    

    private static DialogDataEntry createDialogEntry(String label, String displayName, String text) {
        DialogDataEntry dialog = new DialogDataEntry(label, displayName, "<dark_gray>" + text);
        dialog.setDialogOptions(new DialogOptionsData(
            true, true, true, null, null, null, DialogButtonConditionMode.HIDE));
        return dialog;
    }

    private static void addEvidenceTopic(
        DialogDataSet dialogs, DialogDataEntry evidenceMenu, String npcName, String npcId,
        String evidenceId, String question) {
        String repeatLabel = "jul_evidence_repeat_" + evidenceId;

        DialogDataEntry repeat = createDialogEntry(
            repeatLabel, npcName,
            "Dokumentet er registrert. Spill av reaksjonen på nytt om du vil.");
        ActionDataSet replayActions = new ActionDataSet();
        replayActions.add(new ActionDataEntry(
            ActionDataType.CUSTOM, REPLAY_EVIDENCE_CHAT_ACTION + " " + npcId + " " + evidenceId));
        replayActions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
        repeat.setDialogButton(new DialogButtonEntry(
            "Spill av reaksjonen på nytt", "jul_replay_" + evidenceId, replayActions));
        repeat.setDialogButton(openDialogButton("Tilbake", "jul_evidence"));
        repeat.setDialogButton(new DialogButtonEntry(
            "Avslutt", DialogButtonType.CLOSE));
        dialogs.addDialog(repeat);

        String pair = npcId + ":" + evidenceId;
        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM,
            RECORD_EVIDENCE_DELIVERY_ACTION + " " + npcId + " " + evidenceId));
        // Close the menu immediately so the timed NPC response is readable in chat.
        actions.add(new ActionDataEntry(ActionDataType.CLOSE_DIALOG, ""));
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
            "Gjenta: " + question.replace("Jeg fant ", ""),
            "jul_repeat_" + evidenceId, repeatActions);
        revisit = revisit.withConditions(Set.of(
            new ConditionDataEntry(PRESENTED_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(revisit);
    }

    private static DialogButtonEntry openDialogButton(String buttonText, String targetLabel) {
        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        return new DialogButtonEntry(buttonText, targetLabel + "_button", actions);
    }

}
