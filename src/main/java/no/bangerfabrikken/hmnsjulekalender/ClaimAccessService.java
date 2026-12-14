package no.bangerfabrikken.hmnsjulekalender;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Narrow FTB Chunks compatibility for the opt-in mystery mode.
 *
 * FTB Chunks exposes a per-player protection bypass flag but no per-interaction
 * allow-list API. We enable that flag only around a permitted door/search action,
 * then immediately restore its previous value.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class ClaimAccessService {
    private static final Map<UUID, Boolean> EVENT_BYPASS = new HashMap<>();
    private static final Map<UUID, Set<TrackedBlock>> DUG_BLOCKS = new HashMap<>();
    private static final double RESTORE_DISTANCE_SQR = 8.0D * 8.0D;

    private record TrackedBlock(ResourceKey<Level> dimension, BlockPos position, BlockState originalState) {}

    private ClaimAccessService() {}

    public static void enter(ServerPlayer player) {
        // Claim access is granted only around an explicitly allowed action.
    }

    public static void leave(ServerPlayer player) {
        if (player == null) return;
        restoreDugBlocks(player);
        restoreTemporaryBypass(player);
    }

    public static void onDisconnect(ServerPlayer player) {
        leave(player);
    }

    private static Boolean getFtbBypass(ServerPlayer player) {
        try {
            Object manager = ftbManager();
            if (manager == null) return null;
            Method method = manager.getClass().getMethod("getBypassProtection", UUID.class);
            return (Boolean) method.invoke(manager, player.getUUID());
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static void setFtbBypass(ServerPlayer player, boolean value) {
        try {
            Object manager = ftbManager();
            if (manager == null) return;
            Method method = manager.getClass().getMethod("setBypassProtection", UUID.class, boolean.class);
            method.invoke(manager, player.getUUID(), value);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // FTB Chunks is optional. Vanilla/unclaimed areas still work without it.
        }
    }

    private static void temporarilyEnableFtbBypass(ServerPlayer player) {
        Boolean original = getFtbBypass(player);
        if (original == null) return;
        EVENT_BYPASS.put(player.getUUID(), original);
        setFtbBypass(player, true);
    }

    private static void restoreTemporaryBypass(ServerPlayer player) {
        Boolean original = EVENT_BYPASS.remove(player.getUUID());
        if (original != null) setFtbBypass(player, original);
    }

    private static Object ftbManager() throws ReflectiveOperationException {
        Class<?> apiClass = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI");
        Object api = apiClass.getMethod("api").invoke(null);
        return api.getClass().getMethod("getManager").invoke(api);
    }

    private static boolean isShovel(ServerPlayer player) {
        return player.getMainHandItem().is(net.minecraft.tags.ItemTags.SHOVELS);
    }

    /** The exact set of cover blocks that the mystery can safely restore after digging. */
    public static boolean isSupportedBuriedCover(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
            || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
            || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)
            || state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK);
    }

    private static boolean isAllowedMysteryDoor(ServerPlayer player, BlockPos pos, BlockState state) {
        if (!(state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES))) {
            return false;
        }
        return MysterySavedData.get(player.serverLevel()).isMysteryDoor(
            player.serverLevel().dimension().location().toString(), pos);
    }

    private static boolean isBuriedSearchBlock(ServerPlayer player, BlockPos pos) {
        return VirtualEvidenceService.findBuriedEvidenceNear(player, pos) != null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        // Buttons and levers are legitimate world controls (not building). Keep them usable
        // in mystery mode so elevator controls, gates and puzzle mechanisms still work.
        if (state.getBlock() instanceof ButtonBlock || state.getBlock() instanceof LeverBlock) {
            temporarilyEnableFtbBypass(player);
            return;
        }

        if (isAllowedMysteryDoor(player, pos, state)) {
            // Directly toggle vanilla door families so iron doors work without redstone.
            if (state.getBlock() instanceof DoorBlock door) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                door.setOpen(player, level, state, pos, !door.isOpen(state));
                return;
            }
            if (state.getBlock() instanceof TrapDoorBlock && state.hasProperty(TrapDoorBlock.OPEN)) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, !state.getValue(TrapDoorBlock.OPEN)), 3);
                return;
            }
            if (state.getBlock() instanceof FenceGateBlock && state.hasProperty(FenceGateBlock.OPEN)) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, !state.getValue(FenceGateBlock.OPEN)), 3);
                return;
            }
            temporarilyEnableFtbBypass(player);
            return;
        }

        // Preserve the existing virtual clue interaction (the marker is client-side only).
        String marker = MysterySavedData.get(level).findEvidenceAtMarker(
            level.dimension().location().toString(), pos);
        if (marker != null && state.isAir()) {
            temporarilyEnableFtbBypass(player);
            return;
        }

        // Shovel searching remains a right-click action, but only at an assigned cache site.
        if (isShovel(player) && event.getFace() == Direction.UP
            && state.is(BlockTags.MINEABLE_WITH_SHOVEL)
            && isBuriedSearchBlock(player, pos)) {
            temporarilyEnableFtbBypass(player);
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && JulModeService.isActive(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        // A buried clue is a single physical cover block. Breaking that exact block
        // reveals a player-specific chest marker in the hole; no arbitrary three-block search.
        String evidenceId = VirtualEvidenceService.findBuriedEvidenceNear(player, pos);
        if (!isShovel(player) || !isSupportedBuriedCover(state) || evidenceId == null) {
            event.setCanceled(true);
            return;
        }

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.revealBuriedCache(player, evidenceId)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal(
                "§7Denne cachen er allerede åpnet eller ikke tilgjengelig for deg."), true);
            return;
        }

        DUG_BLOCKS.computeIfAbsent(player.getUUID(), ignored -> new HashSet<>())
            .add(new TrackedBlock(player.serverLevel().dimension(), pos.immutable(), state));
        temporarilyEnableFtbBypass(player);
        player.displayClientMessage(Component.literal(
            "§6§lDU FANT NOE! §fJorda gir etter, og en kiste kommer til syne under overflaten. "
                + "Høyreklikk kisten for å undersøke innholdet."), false);
        VirtualEvidenceService.sync(player, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlockEnd(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) restoreTemporaryBypass(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreakBlockEnd(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) restoreTemporaryBypass(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JulModeService.isActive(player)) return;
        if (player.tickCount % 10 != 0) return;

        Set<TrackedBlock> tracked = DUG_BLOCKS.get(player.getUUID());
        if (tracked == null || tracked.isEmpty()) return;

        tracked.removeIf(block -> {
            if (!block.dimension().equals(player.serverLevel().dimension())
                || player.blockPosition().distSqr(block.position()) > RESTORE_DISTANCE_SQR) {
                restoreGrass(player, block);
                return true;
            }
            return false;
        });
        if (tracked.isEmpty()) DUG_BLOCKS.remove(player.getUUID());
    }

    private static void restoreDugBlocks(ServerPlayer player) {
        Set<TrackedBlock> tracked = DUG_BLOCKS.remove(player.getUUID());
        if (tracked == null) return;
        for (TrackedBlock block : tracked) restoreGrass(player, block);
    }

    private static void restoreGrass(ServerPlayer player, TrackedBlock block) {
        ServerLevel level = player.getServer().getLevel(block.dimension());
        if (level == null) return;
        level.getChunkAt(block.position());
        if (level.getBlockState(block.position()).isAir()) {
            level.setBlock(block.position(), block.originalState(), 3);
        }
    }
}
