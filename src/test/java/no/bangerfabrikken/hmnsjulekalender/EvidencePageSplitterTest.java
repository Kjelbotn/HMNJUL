package no.bangerfabrikken.hmnsjulekalender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EvidencePageSplitterTest {
    @Test
    void keepsEveryPageWithinMinecraftPageLimit() {
        String input = String.join(" ", java.util.Collections.nCopies(180,
            "Etterforskningen fortsetter ved juletreet."));
        List<String> pages = EvidencePageSplitter.splitPages(input);

        assertFalse(pages.isEmpty());
        assertTrue(pages.stream().allMatch(page ->
            !page.isBlank() && page.length() <= EvidencePageSplitter.MAX_PAGE_CHARS));
        assertEquals(removeWhitespace(input), removeWhitespace(String.join(" ", pages)));
    }

    @Test
    void splitsOneVeryLongWordWithoutDroppingCharacters() {
        String input = "NORDLYS17".repeat(100);
        List<String> pages = EvidencePageSplitter.splitPages(input);

        assertTrue(pages.size() > 1);
        assertTrue(pages.stream().allMatch(page ->
            !page.isBlank() && page.length() <= EvidencePageSplitter.MAX_PAGE_CHARS));
        assertEquals(input, String.join("", pages).replace("\\n", "").replace(" ", ""));
    }

    @Test
    void preservesAllParagraphTextWhenPagesWrap() {
        String first = "Første avsnitt. ".repeat(30).trim();
        String second = "Andre avsnitt med nye opplysninger. ".repeat(30).trim();
        List<String> pages = EvidencePageSplitter.splitPages(first + "\\n\\n" + second);

        assertTrue(pages.stream().allMatch(page ->
            page.length() <= EvidencePageSplitter.MAX_PAGE_CHARS));
        String combined = String.join(" ", pages);
        assertTrue(combined.contains("Første avsnitt."));
        assertTrue(combined.contains("Andre avsnitt"));
        assertEquals(removeWhitespace(first + second), removeWhitespace(combined));
    }

    @Test
    void returnsNoPagesForNullOrBlankInput() {
        assertTrue(EvidencePageSplitter.splitPages(null).isEmpty());
        assertTrue(EvidencePageSplitter.splitPages("  \\n \\t ").isEmpty());
    }

    private static String removeWhitespace(String value) {
        return value.replaceAll("\\s+", "");
    }
}
