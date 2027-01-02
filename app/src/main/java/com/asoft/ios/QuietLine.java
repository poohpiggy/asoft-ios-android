package com.asoft.ios;

import java.util.ArrayList;
import java.util.List;

/**
 * The home screen's one quiet line (DESIGN.md: no boxes, no banners): of everything that wants a word (an update, a stopped
 * run, power saving, a held CPU) the most important shows, as small grey text whose first word is coloured; the others wait
 * in the overflow's sheet. Pure, so a JVM test can check the order.
 */
final class QuietLine {
    private QuietLine() {}

    /** The kinds, most important first (a larger rank wins). */
    static final int RANK_CRITICAL_UPDATE = 6, RANK_RECORD = 5, RANK_IMPORTANT_UPDATE = 4, RANK_POWER = 3, RANK_CPU = 2, RANK_UPDATE = 1, RANK_OLD_INSTALL = 3;

    /** One thing that wants a word: its rank, its text (the first word is coloured with @color), its shorter overflow menu row text, and a key for the caller. */
    static final class Item {
        final int rank;
        final String key, text, menuText;
        final int color;

        Item(int rank, String key, String text, int color) {
            this(rank, key, text, text, color);
        }

        Item(int rank, String key, String text, String menuText, int color) {
            this.rank = rank;
            this.key = key;
            this.text = text;
            this.menuText = menuText == null || menuText.isEmpty() ? text : menuText;
            this.color = color;
        }
    }

    /** The items, most important first; equal ranks keep the order they came in. */
    static List<Item> order(List<Item> items) {
        List<Item> out = new ArrayList<>(items);
        // a stable insertion sort: lists here have a handful of items
        for (int i = 1; i < out.size(); i++) {
            Item x = out.get(i);
            int j = i - 1;
            while (j >= 0 && out.get(j).rank < x.rank) {
                out.set(j + 1, out.get(j));
                j--;
            }
            out.set(j + 1, x);
        }
        return out;
    }

    /** The update's rank from UpdateCheck's level. */
    static int updateRank(int level) {
        return level == UpdateCheck.CRITICAL ? RANK_CRITICAL_UPDATE : level == UpdateCheck.IMPORTANT ? RANK_IMPORTANT_UPDATE : RANK_UPDATE;
    }

    /** The end of the first word (the length to colour); the whole text when it has one word. */
    static int firstWordEnd(String s) {
        int i = 0;
        while (i < s.length() && !Character.isWhitespace(s.charAt(i)) && s.charAt(i) != '·') {
            i++;
        }
        return i;
    }
}
