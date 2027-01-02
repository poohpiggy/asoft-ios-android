package com.asoft.ios;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class QuietLineTest {
    private static QuietLine.Item item(int rank, String key) {
        return new QuietLine.Item(rank, key, key, 0);
    }

    @Test
    public void theMostImportantComesFirstAndTiesKeepTheirOrder() {
        List<QuietLine.Item> l = new ArrayList<>();
        l.add(item(QuietLine.RANK_UPDATE, "update"));
        l.add(item(QuietLine.RANK_CPU, "cpu"));
        l.add(item(QuietLine.RANK_RECORD, "record"));
        l.add(item(QuietLine.RANK_CPU, "cpu2"));
        List<QuietLine.Item> o = QuietLine.order(l);
        assertEquals("record", o.get(0).key);
        assertEquals("cpu", o.get(1).key);
        assertEquals("cpu2", o.get(2).key);
        assertEquals("update", o.get(3).key);
    }

    @Test
    public void aCriticalUpdateOutranksARecordAndAPlainOneDoesNot() {
        assertEquals(true, QuietLine.updateRank(UpdateCheck.CRITICAL) > QuietLine.RANK_RECORD);
        assertEquals(true, QuietLine.updateRank(UpdateCheck.IMPORTANT) < QuietLine.RANK_RECORD);
        assertEquals(QuietLine.RANK_UPDATE, QuietLine.updateRank(0));
    }

    @Test
    public void theFirstWordEndsAtASpace() {
        assertEquals(6, QuietLine.firstWordEnd("Slower · the CPU"));
        assertEquals(3, QuietLine.firstWordEnd("CPU"));
        assertEquals(0, QuietLine.firstWordEnd(""));
    }

    @Test
    public void anItemCarriesItsOwnMenuTextWithoutParsingEnglish() {
        QuietLine.Item plain = new QuietLine.Item(QuietLine.RANK_RECORD, "record", "iOS 27 crashed", 0);
        assertEquals("iOS 27 crashed", plain.menuText);
        QuietLine.Item shorter = new QuietLine.Item(QuietLine.RANK_POWER, "power",
                "速度较慢 · 已开启省电模式。点按前往设置。", "速度较慢 · 已开启省电模式", 0);
        assertEquals("速度较慢 · 已开启省电模式", shorter.menuText);
    }
}
