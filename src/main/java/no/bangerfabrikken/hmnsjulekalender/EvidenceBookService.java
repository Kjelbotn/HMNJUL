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

/** Creates readable case documents for evidence discovered by a player. */
public final class EvidenceBookService {
    private static final int MAX_PAGE_CHARS = 230;

    private EvidenceBookService() {}

    /** Builds a fresh, player-owned evidence document without putting it in any inventory. */
    public static ItemStack createBook(String evidenceId) {
        if (evidenceId == null || evidenceId.startsWith("julebjelle_")) return ItemStack.EMPTY;
        EvidenceCatalog.Evidence evidence = EvidenceCatalog.get(evidenceId).orElse(null);
        if (evidence == null) return ItemStack.EMPTY;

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
        book.set(DataComponents.CUSTOM_NAME,
            Component.literal("§6Saksdokument: §f" + evidence.title()));
        return book;
    }

    public static void give(ServerPlayer player, String evidenceId) {
        if (player == null) return;
        ItemStack book = createBook(evidenceId);
        if (book.isEmpty()) return;
        if (!player.getInventory().add(book)) player.drop(book, false);
        player.displayClientMessage(Component.literal(
            "§6§lDOKUMENT MOTTATT §8» §f" + book.getHoverName().getString()
                + " §7er lagt i inventaret ditt som en lesbar bok."), false);
    }

    /** Splits long sections into readable pages below the configured page-size limit. */
    private static List<String> splitPages(String text) {
        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        for (String paragraph : text.strip().split("\\n\\s*\\n")) {
            StringBuilder paragraphPage = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                if (word.isEmpty()) continue;

                // A single unusually long token must not bypass the page-size guard.
                if (word.length() > MAX_PAGE_CHARS) {
                    if (paragraphPage.length() > 0) {
                        appendParagraphPage(pages, page, paragraphPage);
                        paragraphPage.setLength(0);
                    }
                    int start = 0;
                    while (start < word.length()) {
                        int end = Math.min(start + MAX_PAGE_CHARS, word.length());
                        appendPage(pages, page, word.substring(start, end));
                        start = end;
                    }
                    continue;
                }

                int extra = paragraphPage.length() == 0 ? word.length() : word.length() + 1;
                if (paragraphPage.length() + extra > MAX_PAGE_CHARS) {
                    appendParagraphPage(pages, page, paragraphPage);
                    paragraphPage.setLength(0);
                }
                if (paragraphPage.length() > 0) paragraphPage.append(' ');
                paragraphPage.append(word);
            }
            if (paragraphPage.length() > 0) appendParagraphPage(pages, page, paragraphPage);
        }
        if (page.length() > 0) pages.add(page.toString());
        return List.copyOf(pages);
    }

    private static void appendParagraphPage(
        List<String> pages, StringBuilder currentPage, StringBuilder paragraphPage) {
        if (currentPage.length() > 0
            && currentPage.length() + paragraphPage.length() + 2 > MAX_PAGE_CHARS) {
            pages.add(currentPage.toString());
            currentPage.setLength(0);
        }
        if (currentPage.length() > 0) currentPage.append("\n\n");
        currentPage.append(paragraphPage);
    }

    private static void appendPage(List<String> pages, StringBuilder currentPage, String text) {
        if (currentPage.length() > 0 && currentPage.length() + text.length() > MAX_PAGE_CHARS) {
            pages.add(currentPage.toString());
            currentPage.setLength(0);
        }
        if (currentPage.length() > 0) currentPage.append("\n");
        currentPage.append(text);
    }
}
