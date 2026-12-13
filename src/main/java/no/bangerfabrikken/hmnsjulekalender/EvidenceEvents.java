package no.bangerfabrikken.hmnsjulekalender;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class EvidenceEvents {
    private EvidenceEvents() {}

    @SubscribeEvent
    public static void onRightClickEvidence(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!JulModeService.isActive(player)) return;

        MysterySavedData data = MysterySavedData.get(level);
        String id = data.findEvidenceAtMarker(
            level.dimension().location().toString(), event.getPos());
        if (id == null) return;

        // A stale client-side marker must never bypass the player's current story stage.
        if (!VirtualEvidenceService.isAvailableFor(player, id)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            VirtualEvidenceService.sync(player, true);
            player.displayClientMessage(Component.literal(
                "§7Dette sporet er ikke tilgjengelig ennå. Følg neste steg i etterforskningen."), true);
            return;
        }

        // The lectern exists only in this player's client. Never let vanilla interact with
        // the real air block or the block underneath the marker.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        EvidenceCatalog.get(id).ifPresent(evidence -> {
            int previousChapter = EasyNpcIntegration.chapterFor(player);
            if (data.collectEvidence(player, id)) {
                EasyNpcIntegration.notifyChapterAdvance(player, previousChapter);
                player.displayClientMessage(Component.literal(
                    "§6§lBEVIS FUNNET: §f" + evidence.title()
                        + "\n§7Lagt til i etterforskningsmappen. Skriv §f/jul bevis§7 for å lese det."),
                    false);
                VirtualEvidenceService.sync(player, true);
                EasyNpcIntegration.notifyNextObjective(player);
            } else {
                player.displayClientMessage(Component.literal(
                    "§7Du har allerede registrert dette beviset i etterforskningsmappen."),
                    true);
                VirtualEvidenceService.sync(player, true);
            }
        });
    }
}
