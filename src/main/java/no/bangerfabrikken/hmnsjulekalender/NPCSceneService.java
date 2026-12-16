package no.bangerfabrikken.hmnsjulekalender;

import de.markusbordihn.easynpc.api.action.EasyNPCActionHandler;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

/** Player-scoped, administrator-authored NPC paths with up to ten nodes per scene. */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class NPCSceneService {
    private static final double ARRIVAL_DISTANCE_SQR = 2.8D * 2.8D;
    private static final double PLAYER_CHECKPOINT_DISTANCE_SQR = 3.5D * 3.5D;
    private static final Map<UUID, ActiveScene> ACTIVE_BY_PLAYER = new HashMap<>();
    private static final Map<UUID, UUID> OWNER_BY_NPC = new HashMap<>();

    private record ActiveScene(UUID npcId, String sceneId, int nodeIndex, int ticks, boolean waitingForPlayer) {
        ActiveScene advance(int nextNode, boolean waiting) {
            return new ActiveScene(npcId, sceneId, nextNode, 0, waiting);
        }
        ActiveScene tick() { return new ActiveScene(npcId, sceneId, nodeIndex, ticks + 10, waitingForPlayer); }
    }

    private NPCSceneService() {}

    private static String pathStorageId(MysterySavedData data, String sceneId) {
        if ("proxmiozz_office".equals(sceneId) && data.scenePath(sceneId).isEmpty()
            && !data.scenePath("proximozz_office").isEmpty()) {
            return "proximozz_office";
        }
        return sceneId;
    }

    private static List<MysterySavedData.ScenePathNode> pathFor(
        MysterySavedData data, String sceneId) {
        return data.scenePath(pathStorageId(data, sceneId));
    }

    public static boolean hasPathForScene(MysterySavedData data, String sceneId, String dimension) {
        List<MysterySavedData.ScenePathNode> path = pathFor(data, sceneId);
        return !path.isEmpty()
            && path.get(0).dimension().equals(dimension)
            && path.stream().allMatch(node -> node.dimension().equals(dimension));
    }

    public static int beginPath(net.minecraft.commands.CommandSourceStack source, String sceneId) {
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID. Bruk små bokstaver, tall og understrek.");
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        data.clearScenePath(sceneId);
        if ("proxmiozz_office".equals(sceneId)) data.clearScenePath("proximozz_office");
        source.sendSuccess(() -> Component.literal("§aNy path opprettet for §f" + sceneId
            + "§a. Stå ved første punkt og bruk /jul admin npc path add " + sceneId + "."), false);
        return 1;
    }

    public static int addPathPoint(net.minecraft.commands.CommandSourceStack source, String sceneId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return fail(source, "Kommandoen må brukes av en spiller.");
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID.");
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String storageId = pathStorageId(data, sceneId);
        List<MysterySavedData.ScenePathNode> existing = data.scenePath(storageId);
        String dimension = player.serverLevel().dimension().location().toString();
        if (!existing.isEmpty() && existing.stream().anyMatch(node -> !node.dimension().equals(dimension))) {
            return fail(source, "Denne pathen inneholder allerede punkter i en annen dimensjon. Start pathen på nytt.");
        }
        if (!existing.isEmpty() && !existing.get(0).dimension().equals(dimension)) {
            return fail(source, "Alle punktene i én NPC-path må være i samme dimensjon.");
        }
        int next = existing.size() + 1;
        if (!data.addScenePathPoint(storageId, dimension, player.blockPosition())) {
            return fail(source, "Pathen har allerede 10 punkter. Fjern et punkt eller start pathen på nytt.");
        }
        source.sendSuccess(() -> Component.literal("§aLagt til punkt §f" + next + "/10 §afor §f" + sceneId
            + " §8(" + player.blockPosition().getX() + " " + player.blockPosition().getY() + " "
            + player.blockPosition().getZ() + ")"), false);
        return 1;
    }

    public static int setStop(net.minecraft.commands.CommandSourceStack source, String sceneId, int index, String instruction) {
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID.");
        instruction = instruction == null ? "" : instruction.replaceAll("\\s+", " ").strip();
        final String stopInstruction = instruction;
        if (instruction.length() > 80) return fail(source, "Instruksjonen kan maks være 80 tegn.");
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        String storageId = pathStorageId(data, sceneId);
        boolean changed = data.setScenePathInstruction(storageId, index, instruction);
        if (!changed) return fail(source, "Fant ikke punktet. Bruk /jul admin npc path list " + sceneId + ".");
        source.sendSuccess(() -> Component.literal("§aPunkt " + index + " stopper nå NPC-en. Instruksjon: §f" + stopInstruction), false);
        return 1;
    }

    public static int removePathPoint(net.minecraft.commands.CommandSourceStack source, String sceneId, int index) {
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID.");
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        String storageId = pathStorageId(data, sceneId);
        if (!data.removeScenePathPoint(storageId, index))
            return fail(source, "Fant ikke punktet du vil fjerne.");
        source.sendSuccess(() -> Component.literal("§aFjernet punkt " + index + " fra " + sceneId + "."), false);
        return 1;
    }

    public static int clearPath(net.minecraft.commands.CommandSourceStack source, String sceneId) {
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID.");
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        data.clearScenePath(sceneId);
        if ("proxmiozz_office".equals(sceneId)) data.clearScenePath("proximozz_office");
        source.sendSuccess(() -> Component.literal("§aSlettet path for " + sceneId + "."), false);
        return 1;
    }

    public static int listPath(net.minecraft.commands.CommandSourceStack source, String sceneId) {
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID.");
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        List<MysterySavedData.ScenePathNode> path = pathFor(data, sceneId);
        source.sendSuccess(() -> Component.literal("§6§lPATH " + sceneId + " §8(" + path.size() + "/10)"), false);
        for (int i = 0; i < path.size(); i++) {
            MysterySavedData.ScenePathNode node = path.get(i);
            int pointNumber = i + 1;
            String stop = node.instruction().isBlank() ? "§7automatisk videre"
                : "§eSTOPP: §f" + node.instruction();
            String validation = validateWaypoint(source, node);
            source.sendSuccess(() -> Component.literal((validation == null ? "§a" : "§c")
                + pointNumber + ". §f" + node.blockPos().getX() + " " + node.blockPos().getY()
                + " " + node.blockPos().getZ() + " §8(" + node.dimension() + ") §7"
                + stop + (validation == null ? " §a[OK]" : " §c[" + validation + "]")), false);
        }
        return 1;
    }

    /** Checks whether a saved NPC destination is loaded and has usable standing clearance. */
    private static String validateWaypoint(
        net.minecraft.commands.CommandSourceStack source, MysterySavedData.ScenePathNode node) {
        ServerLevel targetLevel = null;
        for (ServerLevel candidate : source.getServer().getAllLevels()) {
            if (candidate.dimension().location().toString().equals(node.dimension())) {
                targetLevel = candidate;
                break;
            }
        }
        if (targetLevel == null) return "dimensjonen mangler";
        BlockPos pos = node.blockPos();
        if (!targetLevel.hasChunkAt(pos) || !targetLevel.hasChunkAt(pos.above())
            || !targetLevel.hasChunkAt(pos.below())) {
            return "chunk ikke lastet – reis dit og kjør path list igjen";
        }
        if (!targetLevel.getBlockState(pos).getCollisionShape(targetLevel, pos).isEmpty()
            || !targetLevel.getBlockState(pos.above()).getCollisionShape(targetLevel, pos.above()).isEmpty()) {
            return "blokkert ståplass eller takhøyde";
        }
        if (targetLevel.getBlockState(pos.below()).getCollisionShape(targetLevel, pos.below()).isEmpty()) {
            return "mangler gulv under ståpunktet";
        }
        return null;
    }

    /** Legacy one-point waypoint remains available for existing worlds. */
    public static int setWaypoint(net.minecraft.commands.CommandSourceStack source, String sceneId) {
        if (!(source.getEntity() instanceof ServerPlayer player))
            return fail(source, "Stå på stedet NPC-en skal gå til når du setter veipunktet.");
        if (!isSceneId(sceneId)) return fail(source, "Ugyldig scene-ID.");
        boolean changed = MysterySavedData.get(player.serverLevel()).setSceneWaypoint(
            sceneId, player.serverLevel().dimension().location().toString(), player.blockPosition());
        if (!changed) {
            source.sendSuccess(() -> Component.literal("§7Veipunktet for §f" + sceneId + " §7var allerede lagret på dette stedet."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("§aEldre veipunkt lagret for §f" + sceneId + "§a."), false);
        return 1;
    }

    public static int listWaypoints(net.minecraft.commands.CommandSourceStack source) {
        Map<String, MysterySavedData.SceneWaypoint> waypoints =
            MysterySavedData.get(source.getLevel()).sceneWaypoints();
        source.sendSuccess(() -> Component.literal("§6§lELDRE NPC-VEIPUNKTER §8(" + waypoints.size() + ")"), false);
        waypoints.forEach((id, waypoint) -> source.sendSuccess(() -> Component.literal(
            "§a" + id + " §8— §f" + waypoint.blockPos().getX() + " " + waypoint.blockPos().getY()
                + " " + waypoint.blockPos().getZ() + " §7(" + waypoint.dimension() + ")"), false));
        return 1;
    }

    public static void start(Entity npcEntity, ServerPlayer player, String sceneId) {
        if (npcEntity == null || player == null || !JulModeService.isActive(player)) return;
        if (!(npcEntity instanceof Mob npc)) {
            player.displayClientMessage(Component.literal("§cDenne Easy NPC-figuren støtter ikke pathfinding."), false);
            return;
        }
        UUID owner = OWNER_BY_NPC.get(npc.getUUID());
        if (owner != null && !owner.equals(player.getUUID())) {
            player.displayClientMessage(Component.literal("§e" + npc.getName().getString()
                + " §7følger allerede en annen spiller."), false);
            return;
        }
        cancel(player);
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        List<MysterySavedData.ScenePathNode> path = pathFor(data, sceneId);
        if (path.isEmpty()) {
            MysterySavedData.SceneWaypoint legacy = data.sceneWaypoint(pathStorageId(data, sceneId));
            if (legacy == null) {
                player.displayClientMessage(Component.literal("§cScenen mangler path. Administrator må sette punkter med "
                    + "/jul admin npc path add " + sceneId + "."), false);
                return;
            }
            path = List.of(new MysterySavedData.ScenePathNode(legacy.dimension(), legacy.position(), ""));
        }
        // A same-name NPC copy at a remote story location must not accidentally
        // start the primary NPC's route from the wrong end of the world.
        if (npc.blockPosition().distSqr(path.get(0).blockPos()) > 64.0D) {
            player.displayClientMessage(Component.literal("§7Denne NPC-kopien står ikke ved starten av følge-ruten. Fortsett etterforskningen her, eller bruk /jul luke for neste oppgave."), false);
            return;
        }
        String pathDimension = path.get(0).dimension();
        if (path.stream().anyMatch(node -> !node.dimension().equals(pathDimension))) {
            player.displayClientMessage(Component.literal("§cAlle punktene i NPC-pathen må være i samme dimensjon. Be administrator rette ruten."), false);
            return;
        }
        if (!pathDimension.equals(npc.level().dimension().location().toString())
            || !npc.level().dimension().equals(player.serverLevel().dimension())) {
            player.displayClientMessage(Component.literal("§cNPC, spiller og path må være i samme dimensjon."), false);
            return;
        }
        if (!moveTo(npc, player, data, path.get(0))) {
            player.displayClientMessage(Component.literal("§cNPC-en fant ingen rute til første path-punkt. Kontroller at punktet er tilgjengelig."), false);
            return;
        }
        ACTIVE_BY_PLAYER.put(player.getUUID(), new ActiveScene(npc.getUUID(), sceneId, 0, 0, false));
        OWNER_BY_NPC.put(npc.getUUID(), player.getUUID());
        player.displayClientMessage(Component.literal("§6" + npc.getName().getString()
            + " §8» §fKom, følg etter meg."), false);
    }

    private static boolean moveTo(Mob npc, ServerPlayer player, MysterySavedData data,
        MysterySavedData.ScenePathNode node) {
        ServerLevel level = player.serverLevel();
        if (!node.dimension().equals(level.dimension().location().toString())) return false;
        openRegisteredDoors(player, data, node.dimension(), npc.position(), node.blockPos().getCenter());
        npc.getNavigation().stop();
        return npc.getNavigation().moveTo(node.blockPos().getX() + 0.5D,
            node.blockPos().getY(), node.blockPos().getZ() + 0.5D, 0.6D);
    }

    private static void openRegisteredDoors(ServerPlayer player, MysterySavedData data,
        String dimension, Vec3 routeStart, Vec3 routeEnd) {
        Vec3 route = routeEnd.subtract(routeStart);
        double lengthSqr = route.lengthSqr();
        for (BlockPos pos : data.mysteryDoorsIn(dimension)) {
            Vec3 point = pos.getCenter();
            double progress = lengthSqr < 1.0E-6D ? 0.0D
                : Math.max(0.0D, Math.min(1.0D, point.subtract(routeStart).dot(route) / lengthSqr));
            boolean nearCurrentNpc = point.distanceToSqr(routeStart) <= 25.0D;
            boolean nearDestination = point.distanceToSqr(routeEnd) <= 25.0D;
            boolean nearRouteCorridor = point.distanceToSqr(routeStart.add(route.scale(progress))) <= 36.0D;
            if (!nearCurrentNpc && !nearDestination && !nearRouteCorridor) continue;
            ClaimAccessService.openRegisteredDoorForNpc(player, pos);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        ActiveScene scene = ACTIVE_BY_PLAYER.get(player.getUUID());
        if (scene == null) return;
        if (!JulModeService.isActive(player)) {
            finish(player, scene, "§7NPC-ruten ble avsluttet fordi etterforskningen ikke lenger er aktiv.");
            return;
        }
        Entity entity = findEntity(player, scene.npcId());
        if (!(entity instanceof Mob npc) || !npc.isAlive()) {
            finish(player, scene, "§cNPC-en er ikke tilgjengelig. Scenen ble avbrutt.");
            return;
        }
        if (!npc.level().dimension().equals(player.serverLevel().dimension())) {
            finish(player, scene, "§eNPC-ruten ble avbrutt fordi du forlot dimensjonen.");
            return;
        }
        if (npc.distanceToSqr(player) > 48.0D * 48.0D && !scene.waitingForPlayer()) {
            finish(player, scene, "§eDu har kommet for langt foran NPC-en. Start følge-ruten på nytt når dere er samlet.");
            return;
        }
        List<MysterySavedData.ScenePathNode> path =
            pathFor(MysterySavedData.get(player.serverLevel()), scene.sceneId());
        if (path.isEmpty()) {
            MysterySavedData.SceneWaypoint legacy =
                MysterySavedData.get(player.serverLevel()).sceneWaypoint(
                    pathStorageId(MysterySavedData.get(player.serverLevel()), scene.sceneId()));
            if (legacy != null) path = List.of(new MysterySavedData.ScenePathNode(
                legacy.dimension(), legacy.position(), ""));
        }
        if (scene.nodeIndex() >= path.size()) {
            finish(player, scene, "§aScenen er fullført.");
            return;
        }

        MysterySavedData.ScenePathNode current = path.get(scene.nodeIndex());
        if (scene.waitingForPlayer()) {
            int nextIndex = scene.nodeIndex() + 1;
            if (nextIndex >= path.size()) {
                finish(player, scene, "§aScenen er fullført.");
                return;
            }
            MysterySavedData.ScenePathNode next = path.get(nextIndex);
            if (player.serverLevel().dimension().location().toString().equals(next.dimension())
                && player.position().distanceToSqr(next.blockPos().getCenter()) <= PLAYER_CHECKPOINT_DISTANCE_SQR) {
                // The player has crossed a deliberate scene transition (for example an elevator).
                // Reposition the escort at the far-side checkpoint, then resume ordinary pathfinding.
                npc.getNavigation().stop();
                npc.teleportTo(next.blockPos().getX() + 0.5D, next.blockPos().getY(),
                    next.blockPos().getZ() + 0.5D);
                int followingIndex = nextIndex + 1;
                if (followingIndex >= path.size()) {
                    finish(player, scene.advance(nextIndex, false),
                        "§6" + npc.getName().getString() + " §8» §fDer er du. Vi fortsetter herfra.");
                    return;
                }
                if (!moveTo(npc, player, MysterySavedData.get(player.serverLevel()), path.get(followingIndex))) {
                    finish(player, scene, "§cNPC-en finner ikke neste del av pathen. Kontroller punkt " + (followingIndex + 1) + ".");
                    return;
                }
                ACTIVE_BY_PLAYER.put(player.getUUID(), scene.advance(followingIndex, false));
            }
            return;
        }

        // Keep registered doors open while the NPC is travelling. A door can be outside
        // the initial straight-line corridor when navigation adjusts around walls or corners.
        openRegisteredDoors(player, MysterySavedData.get(player.serverLevel()),
            current.dimension(), npc.position(), current.blockPos().getCenter());

        if (npc.blockPosition().distSqr(current.blockPos()) <= ARRIVAL_DISTANCE_SQR) {
            npc.getNavigation().stop();
            if (!current.instruction().isBlank()) {
                showBubble(npc, current.instruction());
                if (scene.nodeIndex() + 1 < path.size()) {
                    player.displayClientMessage(Component.literal("§e§l" + current.instruction()
                        + " §7(NPC-en venter ved neste punkt.)"), false);
                    ACTIVE_BY_PLAYER.put(player.getUUID(), scene.advance(scene.nodeIndex(), true));
                    return;
                }
                finish(player, scene, "§6" + npc.getName().getString()
                    + " §8» §f" + current.instruction());
                return;
            }
            int nextIndex = scene.nodeIndex() + 1;
            if (nextIndex >= path.size()) {
                finish(player, scene, "§6" + npc.getName().getString()
                    + " §8» §fHer er vi. Se deg rundt – det er dette jeg ville vise deg.");
                return;
            }
            if (!moveTo(npc, player, MysterySavedData.get(player.serverLevel()), path.get(nextIndex))) {
                finish(player, scene, "§cNPC-en finner ikke neste del av pathen. Kontroller punkt " + (nextIndex + 1) + ".");
                return;
            }
            ACTIVE_BY_PLAYER.put(player.getUUID(), scene.advance(nextIndex, false));
            return;
        }

        ActiveScene updated = scene.tick();
        if (updated.ticks() > 1200) {
            finish(player, scene, "§cNPC-en kom seg ikke fram. Sjekk path-punkt " + (scene.nodeIndex() + 1)
                + " og at ruten er fri.");
        } else if (npc.getNavigation().isDone() && updated.ticks() > 60) {
            moveTo(npc, player, MysterySavedData.get(player.serverLevel()), current);
            ACTIVE_BY_PLAYER.put(player.getUUID(), updated);
        } else {
            ACTIVE_BY_PLAYER.put(player.getUUID(), updated);
        }
    }

    private static void showBubble(Mob npc, String message) {
        if (npc instanceof EasyNPC<?> easyNpc) {
            EasyNPCActionHandler.showSpeechBubble(easyNpc, message);
        }
    }

    private static Entity findEntity(ServerPlayer player, UUID entityId) {
        if (player == null || player.getServer() == null) return null;
        for (ServerLevel level : player.getServer().getAllLevels()) {
            Entity entity = level.getEntity(entityId);
            if (entity != null) return entity;
        }
        return null;
    }

    private static void finish(ServerPlayer player, ActiveScene scene, String message) {
        ACTIVE_BY_PLAYER.remove(player.getUUID());
        OWNER_BY_NPC.remove(scene.npcId(), player.getUUID());
        Entity entity = findEntity(player, scene.npcId());
        if (entity instanceof Mob npc) npc.getNavigation().stop();
        player.displayClientMessage(Component.literal(message), false);
    }

    public static void cancel(ServerPlayer player) {
        if (player == null) return;
        ActiveScene scene = ACTIVE_BY_PLAYER.remove(player.getUUID());
        if (scene == null) return;
        OWNER_BY_NPC.remove(scene.npcId(), player.getUUID());
        Entity entity = findEntity(player, scene.npcId());
        if (entity instanceof Mob npc) npc.getNavigation().stop();
    }

    public static void onDisconnect(ServerPlayer player) { cancel(player); }

    private static boolean isSceneId(String sceneId) {
        return sceneId != null && sceneId.matches("[a-z0-9_]{3,48}");
    }

    private static int fail(net.minecraft.commands.CommandSourceStack source, String message) {
        source.sendFailure(Component.literal("§c" + message));
        return 0;
    }
}
