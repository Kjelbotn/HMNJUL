package no.bangerfabrikken.hmnsjulekalender;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Player-specific visibility for registered, non-colliding decorative blocks.
 * The real world state is never changed; only block update packets are sent to each client.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class MysteryPropService {
    private static final double SHOW_DISTANCE_SQR = 256.0D * 256.0D;
    private static final Map<UUID, Map<String, BlockState>> LAST_SENT = new HashMap<>();

    private MysteryPropService() {}

    public static int add(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå i spillet og se direkte på en dekorblokk."));
            return 0;
        }
        HitResult hit = player.pick(8.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("Se direkte på en dekorblokk innen åtte blokker."));
            return 0;
        }
        ServerLevel level = player.serverLevel();
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || level.getBlockEntity(pos) != null
            || !state.getCollisionShape(level, pos).isEmpty()) {
            source.sendFailure(Component.literal(
                "Denne blokken kan ikke brukes som skjult prop. Velg en gjennomtrengelig blokk uten block entity, "
                    + "for eksempel redstone dust, torch, redstone torch, vine eller glow lichen."));
            return 0;
        }
        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        if (data.evidencePlacements().values().stream().anyMatch(p ->
            p.dimension().equals(dimension)
                && (p.anchor().equals(pos) || p.displayPosition().equals(pos)))) {
            source.sendFailure(Component.literal("Denne blokken er allerede brukt av et bevis. Velg en annen posisjon."));
            return 0;
        }
        if (!data.addMysteryProp(dimension, pos)) {
            source.sendFailure(Component.literal("Denne dekorblokken er allerede registrert som mysteriprop."));
            return 0;
        }
        refreshAll(source.getServer().getPlayerList().getPlayers());
        source.sendSuccess(() -> Component.literal(
            "§aRegistrerte " + state.getBlock().getName().getString()
                + " som mysteriprop ved " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                + ". Den vises bare for spillere som er i /jul."), false);
        return 1;
    }

    public static int remove(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå i spillet og se på prop-blokken du vil fjerne."));
            return 0;
        }
        HitResult hit = player.pick(8.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("Se direkte på en registrert prop innen åtte blokker."));
            return 0;
        }
        boolean removed = MysterySavedData.get(player.serverLevel()).removeMysteryProp(
            player.serverLevel().dimension().location().toString(), blockHit.getBlockPos());
        if (!removed) {
            source.sendFailure(Component.literal("Denne blokken er ikke registrert som mysteriprop."));
            return 0;
        }
        refreshAll(source.getServer().getPlayerList().getPlayers());
        source.sendSuccess(() -> Component.literal("§aProp-registreringen er fjernet. Blokken er synlig for alle igjen."), false);
        return 1;
    }

    public static int list(CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        int count = 0;
        source.sendSuccess(() -> Component.literal("§6§lREGISTRERTE MYSTERIPROPS"), false);
        for (ServerLevel level : source.getServer().getAllLevels()) {
            String dimension = level.dimension().location().toString();
            for (BlockPos pos : data.mysteryPropsIn(dimension)) {
                count++;
                BlockPos shown = pos.immutable();
                source.sendSuccess(() -> Component.literal("§a[PROP] §f" + dimension + " §7"
                    + shown.getX() + " " + shown.getY() + " " + shown.getZ()), false);
            }
        }
        final int total = count;
        source.sendSuccess(() -> Component.literal("§7Totalt: §f" + total
            + " §7props. De skjules for spillere uten aktiv /jul-modus."), false);
        return 1;
    }

    public static void sync(ServerPlayer player, boolean force) {
        if (player == null) return;
        ServerLevel level = player.serverLevel();
        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        boolean active = JulModeService.isActive(player);
        Map<String, BlockState> desired = new HashMap<>();

        for (BlockPos pos : data.mysteryPropsIn(dimension)) {
            // Keep the overlay within a generous client-view radius. Server-loaded chunks
            // may belong to other players and should not generate packets for this player.
            if (!level.hasChunkAt(pos)
                || player.blockPosition().distSqr(pos) > SHOW_DISTANCE_SQR) continue;
            BlockState actual = level.getBlockState(pos);
            if (actual.isAir() || level.getBlockEntity(pos) != null
                || !actual.getCollisionShape(level, pos).isEmpty()) continue;
            desired.put(key(dimension, pos), active ? actual : Blocks.AIR.defaultBlockState());
        }

        Map<String, BlockState> sent = LAST_SENT.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>());
        for (String oldKey : Set.copyOf(sent.keySet())) {
            if (desired.containsKey(oldKey)) continue;
            sendActualIfLoaded(player, oldKey);
            sent.remove(oldKey);
        }
        // Chunk data can overwrite a client-only prop overlay when a chunk is reloaded.
        // Reassert the correct state periodically, even when LAST_SENT still matches.
        boolean refresh = force || player.tickCount % 40 == 0;
        for (Map.Entry<String, BlockState> entry : desired.entrySet()) {
            BlockState previous = sent.get(entry.getKey());
            if (refresh || previous == null || !previous.equals(entry.getValue())) {
                BlockPos pos = positionFromKey(entry.getKey());
                player.connection.send(new ClientboundBlockUpdatePacket(pos, entry.getValue()));
                sent.put(entry.getKey(), entry.getValue());
            }
        }
        if (sent.isEmpty()) LAST_SENT.remove(player.getUUID());
    }

    private static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.asLong();
    }

    private static BlockPos positionFromKey(String key) {
        int split = key.lastIndexOf('|');
        return BlockPos.of(Long.parseLong(key.substring(split + 1)));
    }

    private static void sendActualIfLoaded(ServerPlayer player, String key) {
        int split = key.lastIndexOf('|');
        String dimension = key.substring(0, split);
        if (!player.serverLevel().dimension().location().toString().equals(dimension)) return;
        BlockPos pos = BlockPos.of(Long.parseLong(key.substring(split + 1)));
        ServerLevel level = player.serverLevel();
        if (level.hasChunkAt(pos)) {
            player.connection.send(new ClientboundBlockUpdatePacket(pos, level.getBlockState(pos)));
        }
    }

    public static void refreshAll(Iterable<ServerPlayer> players) {
        for (ServerPlayer player : players) sync(player, true);
    }

    public static void forget(ServerPlayer player) {
        if (player != null) LAST_SENT.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) return;
        sync(player, false);
    }
}
