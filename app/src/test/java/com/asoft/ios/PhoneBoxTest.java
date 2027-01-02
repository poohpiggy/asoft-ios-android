package com.asoft.ios;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The drawn iPhone 5s around iOS 7's picture (PhoneBox): the picture's place, the Home button's, and where there is no frame. */
public class PhoneBoxTest {
    /** The S25 Ultra's density (pixels per dp). */
    private static final float D = 3.75f;

    private static int[] screen(PhoneBox.Layout l) {
        return new int[] {l.screenL, l.screenT, l.screenR - l.screenL, l.screenB - l.screenT};
    }

    @Test
    public void onTheS25UltraThePictureStaysWhereItWasAndTheFrameFillsTheBands() {
        PhoneBox.Layout l = PhoneBox.of(1440, 3120, D, 0);
        assertEquals(PhoneBox.BANDS, l.mode);
        // what HostedScreenView and the engine do with the whole view: 1440 wide, 2556 high, 282 black above and below
        assertArrayEquals(HostedTouch.fit(640, 1136, 1440, 3120), screen(l));
        assertArrayEquals(new int[] {0, 282, 1440, 2556}, screen(l));
        // and fitted again into that view it fills it: a touch maps as it did
        assertArrayEquals(new int[] {0, 0, 1440, 2556}, HostedTouch.fit(640, 1136, 1440, 2556));
        // the camera over the earpiece in the upper band
        assertTrue(l.camY + l.camR < l.earY - l.earH / 2);
        assertTrue(l.earY + l.earH / 2 < l.screenT);
        assertEquals(720, l.camX, 0.5f);
    }

    @Test
    public void theHomeButtonTakesItsOwnTouchesAndNeverThePicturesTop() {
        PhoneBox.Layout l = PhoneBox.of(1440, 3120, D, 0);
        assertEquals(720, l.homeX, 0.5f);
        assertTrue(l.homeY - l.homeR > l.screenB && l.homeY + l.homeR < 3120);
        // a finger can hit it: at least 48 dp across
        assertTrue(2 * l.hitHalf >= 48 * D);
        assertTrue(l.home(l.homeX, l.homeY));
        assertTrue(l.home(l.homeX + l.homeR, l.homeY));
        assertFalse(l.home(l.homeX, l.screenB - 1));       // the picture's
        assertFalse(l.home(100, l.homeY));                 // beside it
        assertFalse(l.home(l.camX, l.camY));
    }

    @Test
    public void aSwipeFromJustOffThePictureStillReachesItsEdge() {
        PhoneBox.Layout l = PhoneBox.of(1440, 3120, D, 0);
        float reach = 24 * D;
        assertTrue(l.edge(200, l.screenB + 10, reach));        // Control Center
        assertTrue(l.edge(200, l.screenT - 10, reach));        // notifications
        assertFalse(l.edge(200, l.screenB - 10, reach));       // the picture's own
        assertFalse(l.edge(200, l.screenB + reach + 1, reach));
        assertFalse(l.edge(l.homeX, l.homeY - l.hitHalf + 1, reach));        // the button's
        assertFalse(PhoneBox.none(1080, 1920).edge(5, 5, reach));
    }

    @Test
    public void theEarpieceKeepsUnderTheCamerasCutout() {
        PhoneBox.Layout l = PhoneBox.of(1440, 3120, D, 110);
        assertEquals(PhoneBox.BANDS, l.mode);
        assertTrue(l.earY - l.earH / 2 > 110);
        assertTrue(l.camY - l.camR > 110);
        assertTrue(l.camX + l.camR < l.earX - l.earW / 2);
        assertArrayEquals(new int[] {0, 282, 1440, 2556}, screen(l));
    }

    @Test
    public void otherTallPhonesKeepTheirPictureToo() {
        for (int[] v : new int[][] {{1080, 2340}, {1080, 2400}, {1440, 3088}, {904, 2316}}) {
            PhoneBox.Layout l = PhoneBox.of(v[0], v[1], 2.6f, 0);
            assertEquals(v[0] + "x" + v[1], PhoneBox.BANDS, l.mode);
            assertArrayEquals(HostedTouch.fit(640, 1136, v[0], v[1]), screen(l));
            assertTrue(l.homeY + l.homeR < v[1] && l.homeY - l.homeR > l.screenB);
        }
    }

    @Test
    public void aWideViewHasTheWholePhone() {
        for (int[] v : new int[][] {{1856, 2160}, {2560, 1600}, {3120, 1440}}) {
            PhoneBox.Layout l = PhoneBox.of(v[0], v[1], 2.6f, 0);
            assertEquals(v[0] + "x" + v[1], PhoneBox.BODY, l.mode);
            assertTrue(l.bodyL > 0 && l.bodyT > 0 && l.bodyR < v[0] && l.bodyB < v[1]);
            assertEquals(PhoneBox.ASPECT, (l.bodyR - l.bodyL) / (l.bodyB - l.bodyT), 0.001f);
            assertTrue(l.screenL > l.bodyL && l.screenR < l.bodyR && l.screenT > l.bodyT && l.screenB < l.bodyB);
            // the picture's own shape, so the touches land
            assertEquals(640f / 1136f, (float) (l.screenR - l.screenL) / (l.screenB - l.screenT), 0.002f);
            assertTrue(l.home(l.homeX, l.homeY));
            assertFalse(l.home((l.screenL + l.screenR) / 2f, l.screenB - 2));
        }
    }

    @Test
    public void noRoomNoFrame() {
        // 16:9, a tablet held upright, the sizes of no view
        for (int[] v : new int[][] {{1080, 1920}, {1440, 2560}, {1600, 2560}, {0, 0}}) {
            PhoneBox.Layout l = PhoneBox.of(v[0], v[1], 2.6f, 0);
            assertEquals(v[0] + "x" + v[1], PhoneBox.NONE, l.mode);
            assertEquals(0, l.screenL);
            assertEquals(0, l.screenT);
            assertFalse(l.home(v[0] / 2f, v[1] - 5));
        }
        assertArrayEquals(new int[] {0, 0, 1080, 1920}, screen(PhoneBox.none(1080, 1920)));
    }

    @Test
    public void theChoicesAreTheThreeFinishesAndOff() {
        String[] frames = HostedPrefs.phoneFrames();
        assertEquals(4, frames.length);
        assertEquals("Off", frames[HostedPrefs.PHONE_FRAME_OFF]);
        assertEquals("Silver", frames[Phone5s.SILVER]);
    }
}
