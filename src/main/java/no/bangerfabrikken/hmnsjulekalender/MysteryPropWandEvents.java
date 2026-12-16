package no.bangerfabrikken.hmnsjulekalender;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Wooden-hoe cuboid selector for administrator-only mystery scenery. */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class MysteryPropWandEvents {
    private static final Map<UUID, BlockPos> FIRST = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> SECOND = new ConcurrentHashMap<>();

    private MysteryPropWandEvents() {}

    public static BlockPos[] selection(ServerPlayer player) {
        BlockPos first = FIRST.get(player.getUUID());
        BlockPos second = SECOND.get(player.getUUID());
        return first == null || second == null ? null
            : new BlockPos[] { first.immutable(), second.immutable() };
    }

    public static void clear(ServerPlayer player) {
        if (player == null) return;
        FIRST.remove(player.getUUID());
        SECOND.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || !player.hasPermissions(2)
            || !player.getMainHandItem().is(Items.WOODEN_HOE)) return;
        event.setCanceled(true);
        BlockPos pos = event.getPos().immutable();
        FIRST.put(player.getUUID(), pos);
        SECOND.remove(player.getUUID());
        player.displayClientMessage(Component.literal("§6[PROP-WAND] §fHjørne 1 satt: §e"
            + pos.getX() + " " + pos.getY() + " " + pos.getZ()
            + "§f. Høyreklikk på hjørne 2."), true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || !player.hasPermissions(2)
            || !player.getMainHandItem().is(Items.WOODEN_HOE)) return;
        event.setCanceled(true);
        BlockPos first = FIRST.get(player.getUUID());
        if (first == null) {
            player.displayClientMessage(Component.literal(
                "§e[PROP-WAND] §fMarker hjørne 1 med venstreklikk først."), true);
            return;
        }
        BlockPos second = event.getPos().immutable();
        SECOND.put(player.getUUID(), second);
        long volume = (long) (Math.abs(first.getX() - second.getX()) + 1)
            * (Math.abs(first.getY() - second.getY()) + 1)
            * (Math.abs(first.getZ() - second.getZ()) + 1);
        player.displayClientMessage(Component.literal("§6[PROP-WAND] §fHjørne 2 satt: §e"
            + second.getX() + " " + second.getY() + " " + second.getZ()
            + "§f. Området inneholder §e" + volume
            + " §fblokker. Kjør §a/jul admin prop add§f for å registrere gyldige blokker."), true);
    }
}
