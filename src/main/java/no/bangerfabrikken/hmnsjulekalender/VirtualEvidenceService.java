package no.bangerfabrikken.hmnsjulekalender;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Sends player-only block-state overlays for mystery clues.
 *
 * <p>No real world block is placed, replaced, or removed. The server remains authoritative:
 * the marker is only a temporary barrel-model block state sent to opted-in players near the clue.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class VirtualEvidenceService {
    private static final double SHOW_DISTANCE_SQR = 48.0D * 48.0D;
    public static final int BURIED_SEARCH_RADIUS = 0;
    private record Overlay(String dimension, BlockPos position, BlockState state) {}

    private static final Map<UUID, Set<Overlay>> SHOWN = new HashMap<>();
    private static final Set<UUID> FORCE_REFRESH = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private VirtualEvidenceService() {}

    /**
     * A barrel uses the normal block model renderer. A chest is rendered by its
     * block-entity renderer, so a client-only block-state packet alone can leave it invisible.
     */
    static BlockState markerBlockState() {
        return Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
    }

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

            BlockState markerState = markerBlockState();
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
        MysterySavedData data = MysterySavedData.get(player.serverLevel());

        // The rebuilt story has one linear ten-document spine. No legacy clue,
        // optional collectible, old interview choice, or calendar gate may unlock it.
        return switch (evidenceId) {
            case "hms_logg" -> true;
            case "cell_report" ->
                data.hasEvidenceDelivery(player, "nerdomega", "hms_logg");
            case "vitne_notat" ->
                data.hasEvidenceDelivery(player, "proximozz", "cell_report");
            case "skisse" ->
                data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
                    && data.hasEvidenceConnection(player, "hms_logg", "vitne_notat");
            case "leveranse" ->
                data.hasEvidenceDelivery(player, "xapham", "skisse");
            case "sjopiratskip_manifest" ->
                data.hasEvidenceDelivery(player, "xapham", "leveranse");
            case "casino_regnskap" ->
                data.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest")
                    && data.hasEvidenceConnection(player, "leveranse", "sjopiratskip_manifest");
            case "clockwork_note" ->
                data.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
                    && data.hasEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap");
            case "operator_ledger" ->
                data.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")
                    && data.hasEvidenceConnection(player, "hms_logg", "clockwork_note");
            case "melding" ->
                data.hasEvidenceDelivery(player, "hms", "operator_ledger")
                    && data.hasEvidenceConnection(player, "clockwork_note", "operator_ledger");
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
            // The admin marks the exact cover block. Searching it overlays a barrel-model marker at that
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
        for (String evidenceId : data.evidenceFrameIds()) {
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
