package no.bangerfabrikken.hmnsjulekalender;

import java.util.ArrayList;
import java.util.List;

/** Splits evidence text into readable Minecraft written-book pages. */
final class EvidencePageSplitter {
    static final int MAX_PAGE_CHARS = 230;

    private EvidencePageSplitter() {}

    static List<String> splitPages(String text) {
        if (text == null || text.isBlank()) return List.of();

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
        if (currentPage.length() > 0) currentPage.append("\\n\\n");
        currentPage.append(paragraphPage);
    }

    private static void appendPage(List<String> pages, StringBuilder currentPage, String text) {
        if (currentPage.length() > 0 && currentPage.length() + text.length() > MAX_PAGE_CHARS) {
            pages.add(currentPage.toString());
            currentPage.setLength(0);
        }
        if (currentPage.length() > 0) currentPage.append('\\n');
        currentPage.append(text);
    }
}
