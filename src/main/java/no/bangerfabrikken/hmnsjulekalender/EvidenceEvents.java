package no.bangerfabrikken.hmnsjulekalender;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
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
        String markerId = data.findEvidenceAtMarker(
            level.dimension().location().toString(), event.getPos());

        // A revealed virtual chest marker is collected with a normal right-click.
        if (markerId != null) {
            // Surface markers replace air. A revealed buried marker may temporarily replace
            // the cover block in this player's client only; the shared world block remains intact.
            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(markerId);
            boolean revealedBuried = placement != null && placement.isBuried()
                && data.isBuriedCacheRevealed(player, markerId);
            if (!level.getBlockState(event.getPos()).isAir() && !revealedBuried) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);

            if (!VirtualEvidenceService.isAvailableFor(player, markerId)) {
                VirtualEvidenceService.sync(player, true);
                player.displayClientMessage(Component.literal(
                    "§7Dette sporet er ikke tilgjengelig ennå. Følg neste steg i etterforskningen."), true);
                ClaimAccessService.restoreTemporaryBypassAfterAction(player);
                return;
            }

            if (placement != null && placement.isBuried()
                && !data.isBuriedCacheRevealed(player, markerId)) {
                player.displayClientMessage(Component.literal(
                    "§7Denne cachen er fremdeles skjult. Let i bakken rundt området med en spade."), true);
                ClaimAccessService.restoreTemporaryBypassAfterAction(player);
                return;
            }

            collectEvidence(player, data, markerId, placement != null && placement.isBuried());
            ClaimAccessService.restoreTemporaryBypassAfterAction(player);
            return;
        }

        // Buried-cache reveal is handled by ClaimAccessService; the shared block stays intact.
    }

    static void collectEvidence(
        ServerPlayer player, MysterySavedData data, String id, boolean buried) {
        EvidenceCatalog.get(id).ifPresent(evidence -> {
            int previousChapter = EasyNpcIntegration.chapterFor(player);
            if (data.collectEvidence(player, id)) {
                EvidenceBookService.give(player, id);
                if (id.startsWith("julebjelle_")) {
                    player.displayClientMessage(Component.literal(
                        "§6§lJULEBJELLE FUNNET! §f" + evidence.title()
                            + "\n§7" + evidence.finding()
                            + "\n§e" + evidence.nextStep()),
                        false);
                } else {
                    player.displayClientMessage(Component.literal(
                        (buried ? "§6§lCACHE ÅPNET: §f" : "§6§lBEVIS FUNNET: §f")
                            + evidence.title()
                            + "\n§7Du har lagt funnet i etterforskningsmappen. Skriv §f/jul bevis§7 for å lese dokumentet."),
                        false);
                }
                VirtualEvidenceService.sync(player, true);
                EasyNpcIntegration.notifyChapterAdvance(player, previousChapter);
                MysteryService.notifyAvailableDeductions(player);
                if (id.startsWith("julebjelle_")) {
                    player.displayClientMessage(Component.literal(
                        "§dValgfritt juleoppdrag §8» §fSkriv §e/jul status §ffor å se hvor mange bjeller du har funnet."),
                        false);
                } else {
                    EasyNpcIntegration.notifyNextObjective(player);
                }
            } else {
                player.displayClientMessage(Component.literal(
                    "§7Du har allerede registrert dette beviset i etterforskningsmappen."), true);
                VirtualEvidenceService.sync(player, true);
            }
        });
    }

    private static boolean isShovel(Item item) {
        return item == Items.WOODEN_SHOVEL
            || item == Items.STONE_SHOVEL
            || item == Items.IRON_SHOVEL
            || item == Items.GOLDEN_SHOVEL
            || item == Items.DIAMOND_SHOVEL
            || item == Items.NETHERITE_SHOVEL;
    }
}
