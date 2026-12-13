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

        // A revealed virtual lectern or cache is collected with a normal right-click.
        if (markerId != null) {
            // A virtual marker may only replace air. Never consume a click intended for
            // a real block if the administrator later builds over the old marker spot.
            if (!level.getBlockState(event.getPos()).isAir()) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);

            if (!VirtualEvidenceService.isAvailableFor(player, markerId)) {
                VirtualEvidenceService.sync(player, true);
                player.displayClientMessage(Component.literal(
                    "§7Dette sporet er ikke tilgjengelig ennå. Følg neste steg i etterforskningen."), true);
                return;
            }

            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(markerId);
            if (placement != null && placement.isBuried()
                && !data.isBuriedCacheRevealed(player, markerId)) {
                player.displayClientMessage(Component.literal(
                    "§7Denne cachen er fremdeles skjult. Let i bakken rundt området med en spade."), true);
                return;
            }

            collectEvidence(player, data, markerId, placement != null && placement.isBuried());
            return;
        }

        // Buried clues are not visible until the player actively searches the ground.
        if (!isShovel(player.getItemInHand(event.getHand()).getItem())) return;
        // Search is performed on the top face of soil/snow, not against a wall or underside.
        if (event.getFace() != net.minecraft.core.Direction.UP) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(BlockTags.MINEABLE_WITH_SHOVEL)) return;

        String buriedId = VirtualEvidenceService.findBuriedEvidenceNear(player, event.getPos());
        if (buriedId == null) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (!data.recordBuriedSearch(player, buriedId, event.getPos())) {
            player.displayClientMessage(Component.literal(
                "§7Du har allerede undersøkt akkurat dette jordstykket. Prøv et annet sted i nærheten."), true);
            return;
        }

        int progress = data.buriedSearchCount(player, buriedId);
        if (progress < VirtualEvidenceService.BURIED_SEARCH_BLOCKS_REQUIRED) {
            String hint = switch (progress) {
                case 1 -> "Spaden skraper mot hardpakket jord under snøen. Det kan ligge noe begravd her ...";
                default -> "Du hører en hul lyd under overflaten. Et siste søk kan avsløre noe.";
            };
            player.displayClientMessage(Component.literal(
                "§6§lDU UNDERSØKER BAKKEN §8(" + progress + "/" + VirtualEvidenceService.BURIED_SEARCH_BLOCKS_REQUIRED + ") §7" + hint), false);
            return;
        }

        data.revealBuriedCache(player, buriedId);
        VirtualEvidenceService.sync(player, true);
        player.displayClientMessage(Component.literal(
            "§6§lNOE GLIMTER I SNØEN! §fDu børster bort det siste laget med snø og finner en liten, værbitt tretønne. "
                + "Høyreklikk tønnen for å hente fram beviset."), false);
    }

    private static void collectEvidence(
        ServerPlayer player, MysterySavedData data, String id, boolean buried) {
        EvidenceCatalog.get(id).ifPresent(evidence -> {
            int previousChapter = EasyNpcIntegration.chapterFor(player);
            if (data.collectEvidence(player, id)) {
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
