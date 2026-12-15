package no.bangerfabrikken.hmnsjulekalender;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Keeps one short, persistent investigation objective above the hotbar.
 * Detailed instructions are deliberately kept out of the action bar.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class ObjectiveHudService {
    private static final int REFRESH_INTERVAL_TICKS = 40;
    private static final int MAX_OBJECTIVE_CHARS = 40;

    private ObjectiveHudService() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!JulModeService.isActive(player)) return;
        if (player.tickCount % REFRESH_INTERVAL_TICKS != 0) return;
        showNow(player);
    }

    /** Shows the current short objective immediately after a progress change. */
    public static void showNow(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return;
        // Do not compete with timed NPC dialogue or the finale for the action bar.
        if (MysteryChatSceneService.isActive(player)) return;
        String objective = EasyNpcIntegration.objectiveHudFor(player);
        if (objective == null || objective.isBlank()) return;
        player.displayClientMessage(
            Component.literal("§6OBJECTIVE §8» §f" + fit(objective)), true);
    }

    static String fit(String objective) {
        if (objective == null || objective.isBlank()) return "";
        String clean = objective.replaceAll("\\s+", " ").strip();
        if (clean.length() <= MAX_OBJECTIVE_CHARS) return clean;
        int cut = clean.lastIndexOf(' ', MAX_OBJECTIVE_CHARS - 1);
        if (cut < 24) cut = MAX_OBJECTIVE_CHARS - 1;
        return clean.substring(0, cut).stripTrailing() + "…";
    }

    public static void clear(ServerPlayer player) {
        if (player != null) player.displayClientMessage(Component.empty(), true);
    }
}
