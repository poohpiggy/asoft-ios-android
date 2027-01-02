package com.asoft.ios;

import java.util.ArrayList;
import java.util.List;

/**
 * The two smoothness switches of iOS 27's start (HostedPrefs.pacing, HostedPrefs.vsyncLock), both off unless the user turns them on:
 * <ul>
 * <li>Frame pacing (the engine's asoft-pacing=0|1|2): xnuhost holds a frame that would share a panel refresh with the one before it
 * until the next refresh's window, so that frames are not shown twice in one refresh and skipped in the next. 1 holds only frames
 * that came within 5 ms of the one before; 2 holds every frame that would share a refresh (more frames shown, a little more
 * delay). The app's part: the panel's vsync times for xnuhost (xhscreen.c).</li>
 * <li>Lock to the panel's refresh (asoft-vsync-lock=1): the guest's display tick is put on the panel's refresh grid. The app also
 * reports when each frame was really shown (xhscreen.c). It needs a kernel that reads the grid; with another kernel the engine
 * says in its log that the kernel does not read it and nothing else changes.</li>
 * </ul>
 * A setting reaches the engine only when runtime.json lists it among the engine's settings (HostedRun.engineKnows): an older
 * engine would refuse a key it does not know. Pure text, so the JVM tests run it (HostedPacingTest).
 */
final class HostedPacing {
    private HostedPacing() {}

    /** The engine's keys (also what runtime.json's engine.settings lists). */
    static final String KEY_PACING = "asoft-pacing", KEY_LOCK = "asoft-vsync-lock";

    static final int[] MODES = {0, 1, 2};

    static int clamp(int mode) {
        return mode == 1 || mode == 2 ? mode : 0;
    }

    static String pacingLabel(int mode) {
        return clamp(mode) == 0 ? Texts.get(R.string.settings_toggle_off) : String.valueOf(clamp(mode));
    }

    static String lockLabel(boolean on) {
        return Texts.get(on ? R.string.settings_toggle_on : R.string.settings_toggle_off);
    }

    static String pacingTitle() {
        return Texts.get(R.string.hosted_pacing_title);
    }

    static String lockTitle() {
        return Texts.get(R.string.hosted_pacing_lock_title);
    }

    /** The corner menu's lines. */
    static String pacingMenu(int mode) {
        return Texts.get(R.string.hosted_setting_menu_item, pacingTitle(), pacingLabel(mode));
    }

    static String lockMenu(boolean on) {
        return Texts.get(R.string.hosted_setting_menu_item, lockTitle(), lockLabel(on));
    }

    /**
     * The choices of the pacing list, in the order of MODES. Frames that would land in the same refresh of the panel are held back
     * to the next one; 1 holds only a frame that came within 5 ms of the one before, 2 every such frame (more frames shown, a
     * little more delay). Used from the next start on.
     */
    static String[] pacingChoices() {
        return new String[] {
                Texts.get(R.string.hosted_pacing_choice_off),
                Texts.get(R.string.hosted_pacing_choice_1),
                Texts.get(R.string.hosted_pacing_choice_2)
        };
    }

    static String lockExplain() {
        return Texts.get(R.string.hosted_pacing_lock_explain);
    }

    /** What a change tells: used from the next start on, or from now (nothing runs). */
    static String chosen(String what, String value, boolean running) {
        return Texts.get(running ? R.string.hosted_pacing_chosen_next_start : R.string.hosted_pacing_chosen_now, what, value);
    }

    /**
     * The --set values for the engine: asoft-pacing=N for N 1 or 2, asoft-vsync-lock=1 for the lock. A switch that is off adds
     * nothing (the engine's default), and neither does one the engine does not know.
     */
    static List<String> sets(int pacing, boolean lock, boolean knowsPacing, boolean knowsLock) {
        List<String> s = new ArrayList<>();
        if (clamp(pacing) > 0 && knowsPacing) {
            s.add(KEY_PACING + "=" + clamp(pacing));
        }
        if (lock && knowsLock) {
            s.add(KEY_LOCK + "=1");
        }
        return s;
    }

    /** The line for the app's log of a start: what was asked and what the engine was given. */
    static String note(int pacing, boolean lock, boolean knowsPacing, boolean knowsLock) {
        String p = clamp(pacing) == 0 ? "off" : clamp(pacing) + (knowsPacing ? "" : " (not passed: this engine does not know it)");
        String l = !lock ? "off" : "on" + (knowsLock ? "" : " (not passed: this engine does not know it)");
        return "frame pacing: " + p + ", lock to the panel's refresh: " + l;
    }
}
