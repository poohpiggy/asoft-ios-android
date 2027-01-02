package com.asoft.ios;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DetailTextTest {
    @Test
    public void aLabelLosesItsEllipsis() {
        assertEquals("Saves", DetailText.noEllipsis("Saves…"));
        assertEquals("Install an .ipa", DetailText.noEllipsis("Install an .ipa..."));
        assertEquals("Erase the iPhone", DetailText.noEllipsis("Erase the iPhone …"));
    }

    @Test
    public void aLabelThatCarriesItsValueIsSplit() {
        assertArrayEquals(new String[] {"Display", "Automatic"}, DetailText.split("Display: automatic…"));
        assertArrayEquals(new String[] {"Small window", "On"}, DetailText.split("Small window: On"));
        assertArrayEquals(new String[] {"A new iPhone's storage", "32 GB"}, DetailText.split("A new iPhone's storage: 32 GB…"));
        assertArrayEquals(new String[] {"iOS 27's memory", "4 GB"}, DetailText.split("iOS 27's memory: 4 GB…"));
        assertArrayEquals(new String[] {"小窗", "开"}, DetailText.split("小窗：开"));
        assertArrayEquals(new String[] {"侧栏收起时的样式", "细线"}, DetailText.split("侧栏收起时的样式：细线…"));
        assertArrayEquals(new String[] {"帧率", "60 Hz"}, DetailText.split("帧率：60 Hz…"));
    }

    @Test
    public void aPlainLabelOrASentenceIsNotSplit() {
        assertArrayEquals(new String[] {"Boot, not from the save", ""}, DetailText.split("Boot, not from the save"));
        assertArrayEquals(new String[] {"Go back to the save of 12 Dec 21:03", ""}, DetailText.split("Go back to the save of 12 Dec 21:03"));
        String sentence = "Rooted mode: Android stops while iOS runs and comes back after it. Experimental";
        assertEquals(sentence, DetailText.split(sentence)[0]);
        String zhSentence = "Root 模式：iOS 运行时 Android 会停止。";
        assertArrayEquals(new String[] {zhSentence, ""}, DetailText.split(zhSentence));
    }

    @Test
    public void theFirstSentenceIsOne() {
        assertEquals("Rooted mode: Android stops while iOS runs. ".trim(), DetailText.firstSentence("Rooted mode: Android stops while iOS runs. Experimental.\n\nMore."));
        assertEquals("One line", DetailText.firstSentence("One line\nsecond"));
        assertEquals("Version 27.0.1 is here.", DetailText.firstSentence("Version 27.0.1 is here."));
        assertEquals("第一句。", DetailText.firstSentence("第一句。第二句。"));
        assertEquals("", DetailText.firstSentence(null));
        assertTrue(DetailText.hasMore("A. B."));
        assertTrue(DetailText.hasMore("第一句。第二句。"));
        assertFalse(DetailText.hasMore("Only one."));
        assertFalse(DetailText.hasMore("只有一句。"));
    }
}
