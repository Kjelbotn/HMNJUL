package no.bangerfabrikken.hmnsjulekalender;

import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Opens an ephemeral, player-owned evidence chest.
 *
 * <p>The visible chest block is a client-only overlay. Its contents live in this
 * per-open server container, never in a shared world block entity. Taking the
 * document records the clue for that player only.
 */
public final class EvidenceChestService {
    private static final int EVIDENCE_SLOT = 4;

    private EvidenceChestService() {}

    /**
     * Creates a fresh container for one player/open. The pickup callback fires once,
     * only after the sole evidence item has actually left the container.
     */
    static SimpleContainer createContents(ItemStack evidenceItem, Runnable onPickup) {
        SimpleContainer contents = new SimpleContainer(9) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return false;
            }
        };
        contents.setItem(EVIDENCE_SLOT, evidenceItem.copy());
        AtomicBoolean secured = new AtomicBoolean(false);
        contents.addListener(changed -> {
            if (changed.isEmpty() && secured.compareAndSet(false, true)) {
                onPickup.run();
            }
        });
        return contents;
    }

    public static boolean open(ServerPlayer player, MysterySavedData data, String evidenceId) {
        if (player == null || data == null || !JulModeService.isActive(player)) return false;
        EvidenceCatalog.Evidence evidence = EvidenceCatalog.get(evidenceId).orElse(null);
        if (evidence == null) return false;

        if (data.hasEvidence(player, evidenceId)) {
            player.displayClientMessage(Component.literal(
                "§7Du har allerede sikret dette beviset. Dokumentet ligger i inventaret eller etterforskningsloggen din."), true);
            VirtualEvidenceService.sync(player, true);
            return false;
        }
        if (!VirtualEvidenceService.isAvailableFor(player, evidenceId)) {
            player.displayClientMessage(Component.literal(
                "§7Dette sporet er ikke tilgjengelig ennå. Følg neste steg i etterforskningen."), true);
            return false;
        }

        ItemStack evidenceItem = EvidenceBookService.createBook(evidenceId);
        if (evidenceItem.isEmpty() && evidenceId.startsWith("julebjelle_")) {
            evidenceItem = new ItemStack(Items.BELL);
            evidenceItem.set(DataComponents.CUSTOM_NAME,
                Component.literal("§dJulebjelle: §f" + evidence.title()));
        }
        if (evidenceItem.isEmpty()) {
            player.displayClientMessage(Component.literal(
                "§cKisten mangler et gyldig bevisobjekt. Kontakt en administrator."), true);
            return false;
        }

        SimpleContainer contents = createContents(evidenceItem,
            () -> EvidenceEvents.collectEvidence(player, data, evidenceId, false));

        player.openMenu(new SimpleMenuProvider(
            (containerId, inventory, openingPlayer) ->
                new ChestMenu(MenuType.GENERIC_9x1, containerId, inventory, contents, 1),
            Component.literal("Etterforskningskiste")));
        return true;
    }
}
