package no.bangerfabrikken.hmnsjulekalender;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

/** Tracks which players have opted into the mystery NPC experience for this session. */
public final class JulModeService {
    private static final Set<UUID> ACTIVE_PLAYERS = ConcurrentHashMap.newKeySet();

    private JulModeService() {}

    public static boolean enter(ServerPlayer player) {
        if (player == null || !ACTIVE_PLAYERS.add(player.getUUID())) return false;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        data.storeOriginalInventory(player, player.getInventory().save(new net.minecraft.nbt.ListTag()));
        player.getInventory().clearContent();
        net.minecraft.world.item.ItemStack shovel = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SHOVEL);
        shovel.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("§6Etterforskerens spade"));
        player.getInventory().add(shovel);
        MysteryPropService.sync(player, true);
        return true;
    }

    public static boolean leave(ServerPlayer player) {
        if (player == null) return false;
        boolean wasActive = ACTIVE_PLAYERS.remove(player.getUUID());
        NPCSceneService.cancel(player);
        ClaimAccessService.leave(player);
        restoreInventory(player);
        MysteryPropService.sync(player, true);
        return wasActive;
    }

    public static void recoverInventory(ServerPlayer player) {
        if (player != null && MysterySavedData.get(player.serverLevel()).hasOriginalInventory(player)) restoreInventory(player);
    }

    private static void restoreInventory(ServerPlayer player) {
        if (player == null) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        net.minecraft.nbt.ListTag snapshot = data.originalInventory(player);
        if (snapshot == null) return;
        player.getInventory().clearContent();
        player.getInventory().load(snapshot);
        data.clearOriginalInventory(player);
        player.getInventory().setChanged();
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null && ACTIVE_PLAYERS.contains(player.getUUID());
    }

    public static void clear() {
        ACTIVE_PLAYERS.clear();
    }
}
