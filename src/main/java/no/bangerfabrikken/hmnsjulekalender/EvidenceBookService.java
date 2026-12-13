package no.bangerfabrikken.hmnsjulekalender;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.core.component.DataComponents;

/** Creates a readable physical case document when a player discovers a clue. */
public final class EvidenceBookService {
    private EvidenceBookService() {}

    public static void give(ServerPlayer player, String evidenceId) {
        if (player == null) return;
        EvidenceCatalog.get(evidenceId).ifPresent(evidence -> {
            if (evidenceId.startsWith("julebjelle_")) return;

            List<Filterable<Component>> pages = new ArrayList<>();
            pages.add(page(evidence.title() + "\n\n" + evidence.description()));
            pages.add(page("HVA FUNNET VISER\n\n" + evidence.finding()));
            pages.add(page("BEGRENSNINGER\n\n" + evidence.limitation()));
            pages.add(page("KRYSSJEKK\n\n" + evidence.crossCheck()
                + "\n\nNESTE STEG\n\n" + evidence.nextStep()));

            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(evidence.title()), "HMS – Etterforskningsmappen",
                0, pages, true));
            book.set(DataComponents.CUSTOM_NAME, Component.literal("§6Saksdokument: §f" + evidence.title()));

            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
            player.displayClientMessage(Component.literal(
                "§6§lDOKUMENT MOTTATT §8» §f" + evidence.title()
                    + " §7er lagt i inventaret ditt som en lesbar bok."), false);
        });
    }

    private static Filterable<Component> page(String text) {
        return Filterable.passThrough(Component.literal(text));
    }
}
