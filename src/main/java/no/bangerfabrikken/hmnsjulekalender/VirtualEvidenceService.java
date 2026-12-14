package no.bangerfabrikken.hmnsjulekalender;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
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
 * the marker is only a client-side lectern state sent to opted-in players near the clue.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class VirtualEvidenceService {
    private static final double SHOW_DISTANCE_SQR = 48.0D * 48.0D;
    public static final int BURIED_SEARCH_RADIUS = 0;
    private record Overlay(String dimension, BlockPos position, BlockState state) {}

    private static final Map<UUID, Set<Overlay>> SHOWN = new HashMap<>();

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
            // Surface markers appear as a temporary chest above their support block.
            // Buried markers appear at the cover block only after this player digs it up.
            if (placement.isBuried() && !data.isBuriedCacheRevealed(player, evidenceId)) continue;

            BlockPos marker = placement.displayPosition();
            if (player.blockPosition().distSqr(marker) > SHOW_DISTANCE_SQR) continue;
            if (!level.hasChunkAt(marker) || !level.getBlockState(marker).isAir()) continue;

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
        int episode = EasyNpcIntegration.chapterFor(player);
        int requiredEpisode = switch (evidenceId) {
            case "vaktliste", "hms_logg" -> 1;
            case "analyse", "vitne_notat" -> 2;
            case "inventar" -> 3;
            case "skisse" -> 3;
            case "leveranse", "sjopiratskip_manifest", "casino_regnskap", "clockwork_note", "operator_ledger", "melding" -> 4;
            case "julebjelle_1", "julebjelle_2", "julebjelle_3" -> 3;
            case "cell_report", "lab_samples", "reactor_report", "museum_catalog", "brewery_ledger", "pub_note", "xmas_symbol", "classic_token" -> 6;
            default -> 1;
        };
        if (episode < requiredEpisode) return false;
        return switch (evidenceId) {
            case "vaktliste" ->
                data.hasInterview(player, "proximozz_topic_0") || data.hasInterview(player, "proximozz_topic_2");
            case "hms_logg" ->
                data.hasEvidenceDelivery(player, "proximozz", "vaktliste");
            case "analyse" ->
                data.hasEvidenceDelivery(player, "nerdomega", "hms_logg");
            case "vitne_notat" ->
                data.hasEvidenceDelivery(player, "nerdomega", "analyse");
            case "inventar" ->
                data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat");
            case "skisse" ->
                data.hasEvidenceDelivery(player, "lfpsas", "inventar");
            case "leveranse" ->
                data.hasEvidenceDelivery(player, "xapham", "skisse");
            case "sjopiratskip_manifest" ->
                data.hasEvidenceDelivery(player, "xapham", "leveranse")
                    && data.hasInterview(player, "proximozz_city_lead");
            case "casino_regnskap" ->
                data.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest");
            case "clockwork_note" ->
                data.hasEvidenceDelivery(player, "nerdomega", "casino_regnskap")
                    && data.hasEvidenceConnection(player, "hms_logg", "casino_regnskap");
            case "operator_ledger" ->
                data.hasEvidenceDelivery(player, "nerdomega", "clockwork_note")
                    && data.hasEvidenceConnection(player, "casino_regnskap", "clockwork_note")
                    && data.hasEvidenceConnection(player, "hms_logg", "clockwork_note");
            case "melding" ->
                data.hasEvidenceDelivery(player, "hms", "operator_ledger")
                    && data.hasEvidenceConnection(player, "hms_logg", "operator_ledger")
                    && data.hasEvidenceConnection(player, "clockwork_note", "operator_ledger");
            // Optional side documents are deliberately outside the twenty-clue main chain.
            // They unlock in sequence after the corresponding main-city investigation.
            case "bonus_sjopiratskip" ->
                data.hasEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest");
            case "bonus_casino_regnskap" ->
                data.hasEvidence(player, "bonus_sjopiratskip");
            case "julebjelle_1" ->
                data.hasInterview(player, "lfpsas_topic_5");
            case "julebjelle_2" ->
                data.hasEvidence(player, "julebjelle_1");
            case "julebjelle_3" ->
                data.hasEvidence(player, "julebjelle_2");
            case "cell_report" -> data.hasEvidenceDelivery(player, "hms", "hms_logg");
            case "lab_samples" ->
                data.hasEvidenceDelivery(player, "proximozz", "cell_report")
                    && data.hasEvidenceConnection(player, "cell_report", "inventar");
            case "reactor_report" ->
                data.hasEvidenceDelivery(player, "nerdomega", "lab_samples")
                    && data.hasEvidenceConnection(player, "lab_samples", "hms_logg");
            case "museum_catalog" ->
                data.hasEvidenceDelivery(player, "xapham", "reactor_report")
                    && data.hasEvidenceConnection(player, "reactor_report", "clockwork_note");
            case "brewery_ledger" ->
                data.hasEvidenceDelivery(player, "proximozz", "museum_catalog")
                    && data.hasEvidenceConnection(player, "museum_catalog", "casino_regnskap");
            case "pub_note" ->
                data.hasEvidenceDelivery(player, "proximozz", "brewery_ledger")
                    && data.hasEvidenceConnection(player, "brewery_ledger", "sjopiratskip_manifest");
            case "xmas_symbol" ->
                data.hasEvidenceDelivery(player, "nerdomega", "pub_note")
                    && data.hasEvidenceConnection(player, "pub_note", "analyse");
            case "classic_token" ->
                data.hasEvidenceDelivery(player, "nerdomega", "xmas_symbol")
                    && data.hasEvidenceConnection(player, "xmas_symbol", "clockwork_note");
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
            // The admin marks the exact cover block. Breaking this block reveals the chest
            // at that same position for this player only.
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
                    frame.setItem(ItemStack.EMPTY, false);
                    frame.setInvisible(true);
                    cleared = true;
                    break;
                }
            }
            if (cleared) data.clearEvidenceFrame(evidenceId);
        }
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
        if (player != null) SHOWN.remove(player.getUUID());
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
        if (player.tickCount % 10 != 0) return;
        sync(player, false);
    }
}
