package no.bangerfabrikken.hmnsjulekalender;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Small, player-scoped scene runner for Easy NPC characters.
 *
 * An NPC can lead one player at a time. Scene destinations are persistent world
 * waypoints configured by an operator. Registered mystery doors are opened before
 * navigation starts and intentionally remain open.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class NPCSceneService {
    private static final double ARRIVAL_DISTANCE_SQR = 2.6D * 2.6D;
    private static final Map<UUID, ActiveScene> ACTIVE_BY_PLAYER = new HashMap<>();
    private static final Map<UUID, UUID> OWNER_BY_NPC = new HashMap<>();

    private record ActiveScene(UUID npcId, String sceneId, BlockPos destination, int ticks) {
        ActiveScene withTicks(int nextTicks) {
            return new ActiveScene(npcId, sceneId, destination, nextTicks);
        }
    }

    private NPCSceneService() {}

    public static int setWaypoint(net.minecraft.commands.CommandSourceStack source, String sceneId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå på stedet NPC-en skal gå til når du setter veipunktet."));
            return 0;
        }
        if (!java.util.Set.of(
            "proximozz_office", "nerdomega_bunker", "lfpsas_garden",
            "xapham_serverroom", "rockthatclock_fourth_floor").contains(sceneId)) {
            source.sendFailure(Component.literal(
                "Ukjent scene-ID. Bruk proximozz_office, nerdomega_bunker, lfpsas_garden, "
                    + "xapham_serverroom eller rockthatclock_fourth_floor."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        data.setSceneWaypoint(sceneId, player.serverLevel().dimension().location().toString(),
            player.blockPosition());
        source.sendSuccess(() -> Component.literal(
            "§aNPC-veipunkt §f" + sceneId + " §alagret ved §f"
                + player.blockPosition().getX() + " " + player.blockPosition().getY() + " "
                + player.blockPosition().getZ() + "§a."), false);
        return 1;
    }

    public static int listWaypoints(net.minecraft.commands.CommandSourceStack source) {
        Map<String, MysterySavedData.SceneWaypoint> waypoints =
            MysterySavedData.get(source.getLevel()).sceneWaypoints();
        source.sendSuccess(() -> Component.literal("§6§lNPC-VEIPUNKTER §8(" + waypoints.size() + ")"), false);
        waypoints.forEach((id, waypoint) -> source.sendSuccess(() -> Component.literal(
            "§a" + id + " §8— §f" + waypoint.blockPos().getX() + " "
                + waypoint.blockPos().getY() + " " + waypoint.blockPos().getZ()
                + " §7(" + waypoint.dimension() + ")"), false));
        return 1;
    }

    public static void start(Entity npcEntity, ServerPlayer player, String sceneId) {
        if (npcEntity == null || player == null || !JulModeService.isActive(player)) return;
        if (!(npcEntity instanceof Mob npc)) {
            player.displayClientMessage(Component.literal(
                "§cDenne Easy NPC-figuren støtter ikke pathfinding-bevegelse."), false);
            return;
        }

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        MysterySavedData.SceneWaypoint waypoint = data.sceneWaypoint(sceneId);
        if (waypoint == null) {
            player.displayClientMessage(Component.literal(
                "§cScenen mangler veipunkt. Administrator må sette §f/jul admin npc waypoint "
                    + sceneId + "§c."), false);
            return;
        }
        String dimension = player.serverLevel().dimension().location().toString();
        if (!dimension.equals(waypoint.dimension()) || npc.level() != player.level()) {
            player.displayClientMessage(Component.literal(
                "§cNPC-en og veipunktet må være i samme dimensjon som spilleren."), false);
            return;
        }

        UUID existingOwner = OWNER_BY_NPC.get(npc.getUUID());
        if (existingOwner != null && !existingOwner.equals(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§e" + npc.getName().getString() + " §7er allerede opptatt med å følge en annen spiller."), false);
            return;
        }

        BlockPos destination = waypoint.blockPos();
        openRegisteredDoors(player.serverLevel(), data, dimension, npc.position(), destination.getCenter());
        npc.getNavigation().stop();
        boolean pathStarted = npc.getNavigation().moveTo(
            destination.getX() + 0.5D, destination.getY(), destination.getZ() + 0.5D, 0.9D);
        if (!pathStarted) {
            player.displayClientMessage(Component.literal(
                "§c" + npc.getName().getString() + " finner ingen farbar rute til veipunktet. "
                    + "Sjekk at gangen er fri og at dørene er registrert."), false);
            return;
        }

        ACTIVE_BY_PLAYER.put(player.getUUID(),
            new ActiveScene(npc.getUUID(), sceneId, destination.immutable(), 0));
        OWNER_BY_NPC.put(npc.getUUID(), player.getUUID());
        player.displayClientMessage(Component.literal(
            "§6" + npc.getName().getString() + " §8» §fKom igjen. Følg etter meg – "
                + "jeg skal vise deg noe."), false);
    }

    private static void openRegisteredDoors(
        ServerLevel level, MysterySavedData data, String dimension, Vec3 routeStart, Vec3 routeEnd) {
        Vec3 route = routeEnd.subtract(routeStart);
        double routeLengthSqr = route.lengthSqr();
        for (BlockPos pos : data.mysteryDoorsIn(dimension)) {
            Vec3 point = pos.getCenter();
            double progress = routeLengthSqr < 1.0E-6D ? 0.0D
                : Math.max(0.0D, Math.min(1.0D, point.subtract(routeStart).dot(route) / routeLengthSqr));
            Vec3 closest = routeStart.add(route.scale(progress));
            if (point.distanceToSqr(closest) > 16.0D) continue;

            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door) {
                if (state.hasProperty(DoorBlock.OPEN) && !state.getValue(DoorBlock.OPEN)) {
                    door.setOpen(null, level, state, pos, true);
                }
            } else if (state.getBlock() instanceof TrapDoorBlock
                && state.hasProperty(TrapDoorBlock.OPEN) && !state.getValue(TrapDoorBlock.OPEN)) {
                level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, true), 3);
            } else if (state.getBlock() instanceof FenceGateBlock
                && state.hasProperty(FenceGateBlock.OPEN) && !state.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, true), 3);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 10 != 0) return;
        ActiveScene scene = ACTIVE_BY_PLAYER.get(player.getUUID());
        if (scene == null) return;

        Entity entity = player.serverLevel().getEntity(scene.npcId());
        if (!(entity instanceof Mob npc) || !npc.isAlive()) {
            finish(player, scene, "§cNPC-en er ikke lenger tilgjengelig. Scenen ble avbrutt.");
            return;
        }
        if (!npc.level().dimension().equals(player.serverLevel().dimension())) {
            finish(player, scene, "§cNPC-en forlot dimensjonen. Scenen ble avbrutt.");
            return;
        }

        if (npc.blockPosition().distSqr(scene.destination()) <= ARRIVAL_DISTANCE_SQR) {
            npc.getNavigation().stop();
            finish(player, scene, "§6" + npc.getName().getString()
                + " §8» §fHer. Se på dette – det er noe jeg ikke ville snakke om ute blant folk.");
            return;
        }

        int ticks = scene.ticks() + 10;
        if (ticks >= 100 && (npc.getNavigation().isDone()
            || ticks % 40 == 0)) {
            npc.getNavigation().moveTo(
                scene.destination().getX() + 0.5D, scene.destination().getY(),
                scene.destination().getZ() + 0.5D, 0.9D);
        }
        if (ticks > 1200) {
            finish(player, scene, "§cNPC-en kom seg ikke fram. Sjekk veipunktet og at ruten er fri.");
            return;
        }
        ACTIVE_BY_PLAYER.put(player.getUUID(), scene.withTicks(ticks));
    }

    private static void finish(ServerPlayer player, ActiveScene scene, String message) {
        ACTIVE_BY_PLAYER.remove(player.getUUID());
        OWNER_BY_NPC.remove(scene.npcId(), player.getUUID());
        player.displayClientMessage(Component.literal(message), false);
    }

    public static void cancel(ServerPlayer player) {
        if (player == null) return;
        ActiveScene scene = ACTIVE_BY_PLAYER.remove(player.getUUID());
        if (scene == null) return;
        OWNER_BY_NPC.remove(scene.npcId(), player.getUUID());
        Entity entity = player.serverLevel().getEntity(scene.npcId());
        if (entity instanceof Mob npc) npc.getNavigation().stop();
    }

    public static void onDisconnect(ServerPlayer player) {
        cancel(player);
    }
}
