package no.bangerfabrikken.hmnsjulekalender;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Narrow FTB Chunks compatibility for the opt-in mystery mode.
 * Buried evidence is revealed only through a client-side block overlay; the shared world block is never broken.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class ClaimAccessService {
    private static final Map<UUID, Boolean> EVENT_BYPASS = new HashMap<>();
    private static final Map<UUID, Integer> BYPASS_EXPIRY_TICK = new HashMap<>();

    private ClaimAccessService() {}

    public static void enter(ServerPlayer player) {
        // Claim access is granted only around an explicitly allowed action.
    }

    public static void leave(ServerPlayer player) {
        if (player != null) restoreTemporaryBypass(player);
    }

    public static void onDisconnect(ServerPlayer player) {
        leave(player);
    }

    private static Boolean getFtbBypass(ServerPlayer player) {
        try {
            Object manager = ftbManager();
            if (manager == null) return null;
            Class<?> managerApi = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunkManager");
            Method method = managerApi.getMethod("getBypassProtection", UUID.class);
            return (Boolean) method.invoke(manager, player.getUUID());
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static void setFtbBypass(ServerPlayer player, boolean value) {
        try {
            Object manager = ftbManager();
            if (manager == null) return;
            Class<?> managerApi = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunkManager");
            Method method = managerApi.getMethod("setBypassProtection", UUID.class, boolean.class);
            method.invoke(manager, player.getUUID(), value);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // FTB Chunks is optional. Vanilla/unclaimed areas still work without it.
        }
    }

    private static void temporarilyEnableFtbBypass(ServerPlayer player) {
        UUID playerId = player.getUUID();
        if (!EVENT_BYPASS.containsKey(playerId)) {
            // Recover an interrupted previous action before reading the original value.
            recoverTemporaryBypass(player);
            Boolean original = getFtbBypass(player);
            if (original == null) return;
            if (!original) {
                MysterySavedData data = MysterySavedData.get(player.serverLevel());
                data.markFtbBypassRestorePending(player);
                try {
                    // Persist before changing FTB's team-level property.
                    player.getServer().overworld().getDataStorage().save();
                } catch (RuntimeException exception) {
                    HMNsJulekalender.LOGGER.error(
                        "Could not persist temporary FTB bypass recovery for {}", player.getGameProfile().getName(), exception);
                    return;
                }
            }
            EVENT_BYPASS.put(playerId, original);
        }
        BYPASS_EXPIRY_TICK.put(playerId, player.tickCount + 10);
        setFtbBypass(player, true);
    }

    private static void rememberTemporaryOpenState(ServerPlayer player, BlockPos pos, BlockState state) {
        if (player == null || state == null || !state.hasProperty(BlockStateProperties.OPEN)) return;
        String dimension = player.serverLevel().dimension().location().toString();
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        boolean newlyJournaled = data.rememberTemporaryDoorState(
            dimension, pos, blockId, state.getValue(BlockStateProperties.OPEN));
        // Persist the original state before toggling the real world block. This makes
        // rollback crash-safe even if the server stops immediately after the click.
        if (newlyJournaled) player.getServer().overworld().getDataStorage().save();
        JulModeService.markTemporaryDoorTouched(dimension, pos);
    }

    private static void restoreTemporaryBypass(ServerPlayer player) {
        UUID playerId = player.getUUID();
        BYPASS_EXPIRY_TICK.remove(playerId);
        Boolean original = EVENT_BYPASS.remove(playerId);
        if (original != null) {
            setFtbBypass(player, original);
            if (!original && Boolean.FALSE.equals(getFtbBypass(player))) {
                MysterySavedData.get(player.serverLevel()).clearFtbBypassRestorePending(player);
            }
        }
    }

    /**
     * FTB stores this bypass on the player's team. Recover it after a crash, when the
     * in-memory original-value map no longer exists.
     */
    public static void recoverTemporaryBypass(ServerPlayer player) {
        if (player == null || EVENT_BYPASS.containsKey(player.getUUID())) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasFtbBypassRestorePending(player)) return;
        setFtbBypass(player, false);
        if (Boolean.FALSE.equals(getFtbBypass(player))) {
            data.clearFtbBypassRestorePending(player);
        }
    }

    /** Called by the evidence handler after it consumes a right-click event. */
    public static void restoreTemporaryBypassAfterAction(ServerPlayer player) {
        if (player != null) restoreTemporaryBypass(player);
    }

    private static Object ftbManager() throws ReflectiveOperationException {
        Class<?> apiClass = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI");
        Object api = apiClass.getMethod("api").invoke(null);
        Class<?> apiContract = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI$API");
        return apiContract.getMethod("getManager").invoke(api);
    }

    /**
     * Opens a registered story door for an escort NPC while journaling its original
     * state. The normal session rollback will close it again when the investigation ends.
     */
    public static boolean openRegisteredDoorForNpc(ServerPlayer player, BlockPos pos) {
        if (player == null || pos == null || !JulModeService.isActive(player)) return false;
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (!isAllowedMysteryDoor(player, pos, state)) return false;

        if (state.getBlock() instanceof DoorBlock door) {
            rememberTemporaryOpenState(player, pos, state);
            BlockState above = level.getBlockState(pos.above());
            BlockState below = level.getBlockState(pos.below());
            if (above.getBlock() == state.getBlock()) rememberTemporaryOpenState(player, pos.above(), above);
            if (below.getBlock() == state.getBlock()) rememberTemporaryOpenState(player, pos.below(), below);
            if (!door.isOpen(state)) door.setOpen(null, level, state, pos, true);
            return true;
        }
        if (state.getBlock() instanceof TrapDoorBlock && state.hasProperty(TrapDoorBlock.OPEN)) {
            rememberTemporaryOpenState(player, pos, state);
            if (!state.getValue(TrapDoorBlock.OPEN)) {
                level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, true), 3);
            }
            return true;
        }
        if (state.getBlock() instanceof FenceGateBlock && state.hasProperty(FenceGateBlock.OPEN)) {
            rememberTemporaryOpenState(player, pos, state);
            if (!state.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, true), 3);
            }
            return true;
        }
        return false;
    }

    private static boolean isShovel(ServerPlayer player) {
        return player.getMainHandItem().is(net.minecraft.tags.ItemTags.SHOVELS);
    }

    /** The exact set of cover blocks that may be searched. The world block is never removed. */
    public static boolean isSupportedBuriedCover(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
            || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
            || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)
            || state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK);
    }

    static boolean isAllowedMysteryDoor(ServerPlayer player, BlockPos pos, BlockState state) {
        if (!(state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES))) {
            return false;
        }
        String dimension = player.serverLevel().dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (state.getBlock() instanceof DoorBlock) {
            // Minecraft doors occupy two blocks. Registering either half must allow
            // interaction with both halves, regardless of which half the player clicks.
            return data.isMysteryDoor(dimension, pos)
                || data.isMysteryDoor(dimension, pos.above())
                || data.isMysteryDoor(dimension, pos.below());
        }
        return data.isMysteryDoor(dimension, pos);
    }

    private static boolean isBuriedSearchBlock(ServerPlayer player, BlockPos pos) {
        return VirtualEvidenceService.findBuriedEvidenceNear(player, pos) != null;
    }

    /**
     * Prevent buckets, flint-and-steel, food and other held-item actions while investigating.
     * Written evidence books are explicitly allowed so players can read documents they collect.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;

        // Evidence is delivered as a normal Written Book. Cancelling RightClickItem for
        // every item also cancels Minecraft's book-open action, making collected clues unreadable.
        if (player.getItemInHand(event.getHand()).is(Items.WRITTEN_BOOK)) return;

        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
    }

    private static boolean isBoundMysteryNpc(Entity entity) {
        return entity != null && entity.getTags().contains(EasyNpcIntegration.NPC_TAG);
    }

    /** Allow conversations with explicitly bound story NPCs inside claims, for this click only. */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onInteractMysteryNpc(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player
            && JulModeService.isActive(player) && isBoundMysteryNpc(event.getTarget())) {
            temporarilyEnableFtbBypass(player);
            // If FTB's same-priority protection listener ran first, only this explicitly
            // bound story NPC interaction is allowed to continue.
            event.setCanceled(false);
        }
    }

    /** NeoForge may dispatch the hand-specific interaction path separately. */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onInteractMysteryNpcSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof ServerPlayer player
            && JulModeService.isActive(player) && isBoundMysteryNpc(event.getTarget())) {
            temporarilyEnableFtbBypass(player);
            event.setCanceled(false);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onMysteryNpcInteractEnd(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && isBoundMysteryNpc(event.getTarget())) {
            restoreTemporaryBypass(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onMysteryNpcInteractSpecificEnd(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof ServerPlayer player && isBoundMysteryNpc(event.getTarget())) {
            restoreTemporaryBypass(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (isAllowedMysteryDoor(player, pos, state)) {
            if (state.getBlock() instanceof DoorBlock door) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                rememberTemporaryOpenState(player, pos, state);
                // A door has two block positions. Journal both halves so a later rollback
                // restores the complete door, even if the interacted half was the upper one.
                BlockState above = level.getBlockState(pos.above());
                BlockState below = level.getBlockState(pos.below());
                if (above.getBlock() == state.getBlock()) rememberTemporaryOpenState(player, pos.above(), above);
                if (below.getBlock() == state.getBlock()) rememberTemporaryOpenState(player, pos.below(), below);
                door.setOpen(player, level, state, pos, !door.isOpen(state));
                return;
            }
            if (state.getBlock() instanceof TrapDoorBlock && state.hasProperty(TrapDoorBlock.OPEN)) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                rememberTemporaryOpenState(player, pos, state);
                level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, !state.getValue(TrapDoorBlock.OPEN)), 3);
                return;
            }
            if (state.getBlock() instanceof FenceGateBlock && state.hasProperty(FenceGateBlock.OPEN)) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                rememberTemporaryOpenState(player, pos, state);
                level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, !state.getValue(FenceGateBlock.OPEN)), 3);
                return;
            }
            // Non-vanilla tagged doors are allowed through at LOWEST priority below.
            return;
        }

        MysterySavedData data = MysterySavedData.get(level);
        String marker = data.findEvidenceAtMarker(level.dimension().location().toString(), pos);
        MysterySavedData.EvidencePlacement placement = marker == null ? null : data.evidencePlacement(marker);
        boolean revealedBuried = placement != null && placement.isBuried()
            && data.isBuriedCacheRevealed(player, marker);
        if (marker != null && (state.isAir() || revealedBuried)) {
            // EvidenceEvents handles this marker at LOWEST priority, even if FTB canceled first.
            event.setCanceled(false);
            return;
        }

        // Right-clicking dirt with a shovel can turn it into a path block. Do not allow
        // that here: buried evidence is revealed by left-click mining, then BreakEvent is canceled.

        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
    }

    /**
     * Allow the mining attempt for a registered clue cover after claim protection runs.
     * The later BreakEvent is canceled, so the shared world block is never removed.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLeftClickBuriedEvidence(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;
        BlockPos pos = event.getPos();
        BlockState state = player.serverLevel().getBlockState(pos);
        if (!isShovel(player) || !isSupportedBuriedCover(state)
            || !isBuriedSearchBlock(player, pos)) return;
        // Run after claim protection and allow the mining attempt to reach BreakEvent.
        // BreakEvent is canceled below, so the shared cover block is never changed.
        event.setCanceled(false);
    }

    @SubscribeEvent
    public static void expireAbandonedBypass(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Integer expiresAt = BYPASS_EXPIRY_TICK.get(player.getUUID());
        if (expiresAt != null && player.tickCount >= expiresAt) restoreTemporaryBypass(player);
        if (player.tickCount % 40 == 0) recoverTemporaryBypass(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && JulModeService.isActive(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        String evidenceId = VirtualEvidenceService.findBuriedEvidenceNear(player, pos);
        if (!isShovel(player) || !isSupportedBuriedCover(state) || evidenceId == null) {
            event.setCanceled(true);
            return;
        }

        // The left-click event was allowed after claim protection. Cancel the actual
        // break here so the shared world cover remains intact for every player.

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.revealBuriedCache(player, evidenceId)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal(
                "§7Denne cachen er allerede åpnet eller ikke tilgjengelig for deg."), true);
            return;
        }

        // Do not break the shared world block. VirtualEvidenceService replaces it with
        // a client-only evidence marker; everyone else keeps seeing the original cover.
        event.setCanceled(true);
        player.displayClientMessage(Component.literal(
            "§6§lDU FANT NOE! §fDu børster bort snøen/jorda. En personlig beviskasse kommer til syne bare for deg. "
                + "Høyreklikk beviskassen for å undersøke innholdet."), false);
        VirtualEvidenceService.sync(player, true);
        VirtualEvidenceService.requestRefresh(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRightClickBlockEnd(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockState state = player.serverLevel().getBlockState(event.getPos());
        if (JulModeService.isActive(player) && isAllowedMysteryDoor(player, event.getPos(), state)
            && !(state.getBlock() instanceof DoorBlock)
            && !(state.getBlock() instanceof TrapDoorBlock)
            && !(state.getBlock() instanceof FenceGateBlock)) {
            // Only allow modded doors with the standard OPEN property so their original
            // state can be journaled and restored when the mystery session ends.
            if (!state.hasProperty(BlockStateProperties.OPEN)) {
                event.setCanceled(true);
                return;
            }
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            String dimension = player.serverLevel().dimension().location().toString();
            for (BlockPos candidate : new BlockPos[] {
                event.getPos(), event.getPos().above(), event.getPos().below()
            }) {
                if (data.isMysteryDoor(dimension, candidate)) {
                    rememberTemporaryOpenState(player, candidate, player.serverLevel().getBlockState(candidate));
                }
            }
            event.setCanceled(false);
        }
    }
}
