package no.bangerfabrikken.hmnsjulekalender;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Sends player-only block-state overlays for mystery clues.
 *
 * <p>No real world block is placed, replaced, or removed. The server remains authoritative:
 * the marker is only a temporary chest block state sent to opted-in players near the clue.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class VirtualEvidenceService {
    private static final double SHOW_DISTANCE_SQR = 48.0D * 48.0D;
    public static final int BURIED_SEARCH_RADIUS = 0;
    private record Overlay(String dimension, BlockPos position, BlockState state) {}

    private static final Map<UUID, Set<Overlay>> SHOWN = new HashMap<>();
    private static final Set<UUID> FORCE_REFRESH = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private VirtualEvidenceService() {}

    public static void sync(ServerPlayer player, boolean force) {
        if (player == null) return;
        ServerLevel level = player.serverLevel();
        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        hideLegacyFrames(player, data);
        if (!JulModeService.isActive(player)) {
            clear(player);
            return;
        }
        Set<Overlay> desired = new HashSet<>();

        for (Map.Entry<String, MysterySavedData.EvidencePlacement> entry
            : data.evidencePlacements().entrySet()) {
            String evidenceId = entry.getKey();
            if (data.hasEvidence(player, evidenceId) || !isAvailableFor(player, evidenceId)) continue;

            MysterySavedData.EvidencePlacement placement = entry.getValue();
            if (!dimension.equals(placement.dimension())) continue;
            // Surface markers replace air above the support block. A buried marker replaces
            // the cover block only in this player's client after the player searches it.
            if (placement.isBuried() && !data.isBuriedCacheRevealed(player, evidenceId)) continue;

            BlockPos marker = placement.displayPosition();
            if (player.blockPosition().distSqr(marker) > SHOW_DISTANCE_SQR) continue;
            if (!level.hasChunkAt(marker)) continue;
            if (!placement.isBuried() && !level.getBlockState(marker).isAir()) continue;

            BlockState markerState = Blocks.CHEST.defaultBlockState();
            desired.add(new Overlay(dimension, marker.immutable(), markerState));
        }

        Set<Overlay> shown = SHOWN.computeIfAbsent(player.getUUID(), ignored -> new HashSet<>());

        for (Overlay overlay : Set.copyOf(shown)) {
            if (!desired.contains(overlay)) {
                restore(player, overlay);
                shown.remove(overlay);
            }
        }

        // Re-send overlays periodically so a newly sent/reloaded chunk cannot leave a clue invisible.
        boolean refresh = force || player.tickCount % 20 == 0;
        for (Overlay overlay : desired) {
            if (refresh || shown.add(overlay)) {
                player.connection.send(new ClientboundBlockUpdatePacket(
                    overlay.position(), overlay.state()));
                shown.add(overlay);
            }
        }

        if (shown.isEmpty()) SHOWN.remove(player.getUUID());
    }

    public static void clear(ServerPlayer player) {
        if (player == null) return;
        FORCE_REFRESH.remove(player.getUUID());
        Set<Overlay> shown = SHOWN.remove(player.getUUID());
        if (shown == null) return;
        for (Overlay overlay : shown) restore(player, overlay);
    }

    /**
     * A clue marker is revealed only after the player completes the preceding story action.
     * Placements are global, but clue discovery is deliberately player-scoped and sequential.
     */
    public static boolean isAvailableFor(ServerPlayer player, String evidenceId) {
        if (player == null || !JulModeService.isActive(player)) return false;
        MysterySavedData d = MysterySavedData.get(player.serverLevel());
        int chapter = EasyNpcIntegration.chapterFor(player);
        int requiredChapter = switch (evidenceId) {
            case "vaktliste", "cell_report", "hms_logg" -> 1;
            case "analyse", "lab_samples", "vitne_notat" -> 2;
            case "inventar", "skisse", "leveranse", "reactor_report" -> 3;
            case "sjopiratskip_manifest", "brewery_ledger", "casino_regnskap", "museum_catalog" -> 4;
            case "pub_note", "clockwork_note", "xmas_symbol" -> 5;
            case "operator_ledger", "classic_token", "melding" -> 6;
            case "julebjelle_1", "julebjelle_2", "julebjelle_3" -> 3;
            default -> 1;
        };
        if (chapter < requiredChapter) return false;

        return switch (evidenceId) {
            case "vaktliste" ->
                d.hasInterview(player, "proximozz_topic_0") || d.hasInterview(player, "proximozz_topic_2");
            case "cell_report" ->
                d.hasEvidenceDelivery(player, "proximozz", "vaktliste")
                    && d.interviewsFor(player).stream().anyMatch(id -> id.startsWith("choice_proximozz_accountability_"));
            case "hms_logg" ->
                d.hasEvidenceDelivery(player, "proximozz", "cell_report");
            case "analyse" ->
                d.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
                    && d.hasEvidenceConnection(player, "vaktliste", "hms_logg")
                    && d.interviewsFor(player).stream().anyMatch(id -> id.startsWith("choice_nerdomega_method_"));
            case "lab_samples" ->
                d.hasEvidenceDelivery(player, "nerdomega", "analyse");
            case "vitne_notat" ->
                d.hasEvidenceDelivery(player, "nerdomega", "lab_samples")
                    && d.hasEvidenceConnection(player, "lab_samples", "hms_logg");
            case "inventar" ->
                d.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
                    && d.hasEvidenceConnection(player, "hms_logg", "vitne_notat")
                    && d.interviewsFor(player).stream().anyMatch(id -> id.startsWith("choice_lfpsas_trust_"));
            case "skisse" ->
                d.hasEvidenceDelivery(player, "lfpsas", "inventar")
                    && d.hasEvidenceConnection(player, "cell_report", "inventar");
            case "leveranse" ->
                d.hasEvidenceDelivery(player, "xapham", "skisse")
                    && d.hasEvidenceConnection(player, "inventar", "skisse")
                    && d.interviewsFor(player).stream().anyMatch(id -> id.startsWith("choice_xapham_audit_"));
            case "reactor_report" ->
                d.hasEvidenceDelivery(player, "xapham", "leveranse")
                    && d.hasEvidenceConnection(player, "skisse", "leveranse");
            case "sjopiratskip_manifest" ->
                d.hasEvidenceDelivery(player, "xapham", "reactor_report")
                    && d.hasInterview(player, "proximozz_city_lead");
            case "brewery_ledger" ->
                d.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")
                    && d.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest");
            case "casino_regnskap" ->
                d.hasEvidenceDelivery(player, "proximozz", "brewery_ledger")
                    && d.hasEvidenceConnection(player, "brewery_ledger", "sjopiratskip_manifest");
            case "museum_catalog" ->
                d.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
                    && d.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap")
                    && d.hasEvidenceConnection(player, "hms_logg", "casino_regnskap");
            case "pub_note" ->
                d.hasEvidenceDelivery(player, "proximozz", "museum_catalog")
                    && d.hasEvidenceConnection(player, "museum_catalog", "casino_regnskap");
            case "clockwork_note" ->
                d.hasEvidenceDelivery(player, "nerdomega", "pub_note")
                    && d.hasEvidenceConnection(player, "pub_note", "analyse");
            case "xmas_symbol" ->
                d.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")
                    && d.hasEvidenceConnection(player, "hms_logg", "clockwork_note")
                    && d.hasEvidenceConnection(player, "casino_regnskap", "clockwork_note")
                    && d.hasEvidenceConnection(player, "reactor_report", "clockwork_note");
            case "operator_ledger" ->
                d.hasEvidenceDelivery(player, "nerdomega", "xmas_symbol")
                    && d.hasEvidenceConnection(player, "xmas_symbol", "clockwork_note");
            case "classic_token" ->
                d.hasEvidenceDelivery(player, "hms", "operator_ledger")
                    && d.hasEvidenceConnection(player, "hms_logg", "operator_ledger")
                    && d.hasEvidenceConnection(player, "clockwork_note", "operator_ledger")
                    && d.interviewsFor(player).stream().anyMatch(id -> id.startsWith("choice_hms_operator_"));
            case "melding" ->
                d.hasEvidenceDelivery(player, "nerdomega", "classic_token")
                    && d.hasEvidenceConnection(player, "classic_token", "operator_ledger");
            case "bonus_sjopiratskip" ->
                d.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest");
            case "bonus_casino_regnskap" ->
                d.hasEvidence(player, "bonus_sjopiratskip");
            case "julebjelle_1" ->
                d.hasInterview(player, "lfpsas_topic_5");
            case "julebjelle_2" ->
                d.hasEvidence(player, "julebjelle_1");
            case "julebjelle_3" ->
                d.hasEvidence(player, "julebjelle_2");
            default -> false;
        };
    }

    /**
     * Resolves a shovel break only when it hits the exact cover block registered by the admin.
     */
    public static String findBuriedEvidenceNear(ServerPlayer player, BlockPos searchedBlock) {
        if (player == null || !JulModeService.isActive(player)) return null;
        String dimension = player.serverLevel().dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String bestId = null;
        double bestDistance = Double.MAX_VALUE;

        for (Map.Entry<String, MysterySavedData.EvidencePlacement> entry
            : data.evidencePlacements().entrySet()) {
            String evidenceId = entry.getKey();
            MysterySavedData.EvidencePlacement placement = entry.getValue();
            if (!placement.isBuried()
                || !dimension.equals(placement.dimension())
                || data.hasEvidence(player, evidenceId)
                || data.isBuriedCacheRevealed(player, evidenceId)
                || !isAvailableFor(player, evidenceId)) {
                continue;
            }

            BlockPos cacheBlock = placement.anchor();
            // The admin marks the exact cover block. Searching it overlays a chest at that
            // position for this player only; the shared world block remains intact.
            if (!searchedBlock.equals(cacheBlock)) continue;
            bestDistance = 0.0D;
            bestId = evidenceId;
            break;
        }
        return bestId;
    }

    /**
     * Old versions used permanent item frames. Clear and hide those frames once their
     * saved placement is encountered; current clues are virtual block overlays instead.
     */
    private static void hideLegacyFrames(ServerPlayer player, MysterySavedData data) {
        for (String evidenceId : data.placedEvidenceIds()) {
            java.util.UUID frameId = data.evidenceFrame(evidenceId);
            if (frameId == null) continue;
            boolean cleared = false;
            for (ServerLevel level : player.getServer().getAllLevels()) {
                Entity entity = level.getEntity(frameId);
                if (entity instanceof ItemFrame frame) {
                    frame.discard();
                    cleared = true;
                    break;
                }
            }
            if (cleared) data.clearEvidenceFrame(evidenceId);
        }
    }

    /** Re-send overlays on the next server tick after a client-predicted shovel break. */
    public static void requestRefresh(ServerPlayer player) {
        if (player != null) FORCE_REFRESH.add(player.getUUID());
    }

    /** Called after an admin removes or moves a clue placement. */
    public static void refreshAll(Iterable<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (JulModeService.isActive(player)) sync(player, true);
            else clear(player);
        }
    }

    /** A disconnect resets session mode; the client is leaving, so no restoration packet is needed. */
    public static void forget(ServerPlayer player) {
        if (player != null) {
            SHOWN.remove(player.getUUID());
            FORCE_REFRESH.remove(player.getUUID());
        }
    }

    private static void restore(ServerPlayer player, Overlay overlay) {
        if (!player.serverLevel().dimension().location().toString().equals(overlay.dimension())) return;
        ServerLevel level = player.serverLevel();
        if (!level.hasChunkAt(overlay.position())) return;
        BlockState actualState = level.getBlockState(overlay.position());
        player.connection.send(new ClientboundBlockUpdatePacket(overlay.position(), actualState));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (FORCE_REFRESH.remove(player.getUUID())) {
            sync(player, true);
            return;
        }
        if (player.tickCount % 10 != 0) return;
        sync(player, false);
    }
}
