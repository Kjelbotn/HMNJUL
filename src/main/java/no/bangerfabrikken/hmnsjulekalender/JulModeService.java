package no.bangerfabrikken.hmnsjulekalender;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tracks the temporary, per-player Christmas mystery session.
 *
 * <p>Sessions deliberately live only in memory: reconnecting or restarting the server returns a
 * player to normal gameplay. Their actual mystery progress is stored separately and is not reset.
 */
public final class JulModeService {
    private static final Set<UUID> ACTIVE_PLAYERS = ConcurrentHashMap.newKeySet();

    private JulModeService() {}

    public static boolean enter(ServerPlayer player) {
        return player != null && ACTIVE_PLAYERS.add(player.getUUID());
    }

    public static boolean leave(ServerPlayer player) {
        return player != null && ACTIVE_PLAYERS.remove(player.getUUID());
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null && ACTIVE_PLAYERS.contains(player.getUUID());
    }

    public static void clear() {
        ACTIVE_PLAYERS.clear();
    }
}
