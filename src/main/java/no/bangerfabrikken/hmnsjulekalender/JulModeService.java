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
        MysteryPropService.sync(player, true);
        return true;
    }

    public static boolean leave(ServerPlayer player) {
        if (player == null) return false;
        boolean wasActive = ACTIVE_PLAYERS.remove(player.getUUID());
        NPCSceneService.cancel(player);
        ClaimAccessService.leave(player);
        MysteryPropService.sync(player, true);
        return wasActive;
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null && ACTIVE_PLAYERS.contains(player.getUUID());
    }

    public static void clear() {
        ACTIVE_PLAYERS.clear();
    }
}
