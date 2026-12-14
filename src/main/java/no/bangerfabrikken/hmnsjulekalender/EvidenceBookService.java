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
    private static final int MAX_PAGE_CHARS = 230;

    private EvidenceBookService() {}

    public static void give(ServerPlayer player, String evidenceId) {
        if (player == null) return;
        EvidenceCatalog.get(evidenceId).ifPresent(evidence -> {
            if (evidenceId.startsWith("julebjelle_")) return;

            List<String> sections = List.of(
                evidence.title() + "\n\n" + evidence.description(),
                "HVA FUNNET VISER\n\n" + evidence.finding(),
                "BEGRENSNINGER\n\n" + evidence.limitation(),
                "KRYSSJEKK\n\n" + evidence.crossCheck()
                    + "\n\nNESTE STEG\n\n" + evidence.nextStep()
                    + "\n\nTrenger du nøyaktig søkepunkt? Bruk /jul koordinater. "
                    + "Bruk /jul luke for å se hele neste oppgave.");
            List<Filterable<Component>> pages = new ArrayList<>();
            for (String section : sections) {
                for (String pageText : splitPages(section)) {
                    pages.add(Filterable.<Component>passThrough(Component.literal(pageText)));
                }
            }

            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(evidence.title()), "HMS Arkiv",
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

    /** Splits long evidence sections into readable pages below Minecraft's page-size limit. */
    private static List<String> splitPages(String text) {
        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        for (String paragraph : text.strip().split("\\n\\s*\\n")) {
            StringBuilder paragraphPage = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                if (word.isEmpty()) continue;
                int extra = paragraphPage.length() == 0 ? word.length() : word.length() + 1;
                if (paragraphPage.length() + extra > MAX_PAGE_CHARS) {
                    if (paragraphPage.length() > 0) {
                        pages.add(paragraphPage.toString());
                        paragraphPage.setLength(0);
                    }
                }
                if (paragraphPage.length() > 0) paragraphPage.append(' ');
                paragraphPage.append(word);
            }
            if (paragraphPage.length() > 0) {
                if (page.length() > 0 && page.length() + paragraphPage.length() + 2 > MAX_PAGE_CHARS) {
                    pages.add(page.toString());
                    page.setLength(0);
                }
                if (page.length() > 0) page.append("\n\n");
                page.append(paragraphPage);
            }
        }
        if (page.length() > 0) pages.add(page.toString());
        return List.copyOf(pages);
    }
}
