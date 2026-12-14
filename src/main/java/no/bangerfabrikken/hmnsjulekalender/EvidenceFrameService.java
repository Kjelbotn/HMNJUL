package no.bangerfabrikken.hmnsjulekalender;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Handles physical evidence papers mounted in administrator-placed item frames. */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class EvidenceFrameService {
    private EvidenceFrameService() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrameInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof ItemFrame frame)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!isEvidenceFrame(player, frame)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        handleDiscovery(frame, player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrameInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof ItemFrame frame)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!isEvidenceFrame(player, frame)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        handleDiscovery(frame, player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrameAttack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof ItemFrame frame)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (isEvidenceFrame(player, frame)) event.setCanceled(true);
    }

    private static boolean isEvidenceFrame(ServerPlayer player, ItemFrame frame) {
        return MysterySavedData.get(player.serverLevel()).evidenceForFrame(frame.getUUID()) != null;
    }

    private static void handleDiscovery(ItemFrame frame, ServerPlayer player) {
        String evidenceId = MysterySavedData.get(player.serverLevel()).evidenceForFrame(frame.getUUID());
        if (evidenceId == null) return;
        if (!JulModeService.isActive(player)) {
            player.displayClientMessage(Component.literal(
                "§7Start etterforskningen med §f/jul §7før du undersøker dokumentene."), true);
            return;
        }

        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (data.hasEvidence(player, evidenceId)) {
            player.displayClientMessage(Component.literal(
                "§7Du har allerede registrert dette dokumentet. Det ligger i etterforskningsmappen din."), true);
            return;
        }
        if (!VirtualEvidenceService.isAvailableFor(player, evidenceId)) {
            player.displayClientMessage(Component.literal(
                "§7Dette dokumentet er ikke tilgjengelig ennå. Følg neste steg i etterforskningen."), true);
            return;
        }
        EvidenceEvents.collectEvidence(player, data, evidenceId, false);
    }
}
