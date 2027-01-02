package com.asoft.ios;

/**
 * The words and the rule of the question before a start (StartConfirm): the title and the plain sentence of the confirmation, and the
 * one memory line that stands in it only while memory is tight. Pure: no Android classes, so a JVM test runs it (StartMemoryTest).
 * <p>
 * "Tight" is the rule the app already had before a start (LowMemory.askBeforeStart): the memory that is available now (MemAvailable)
 * is under what the start takes (HostedPrefs.needBytes of the guest's RAM). Nothing new is defined here.
 * <p>
 * The line has three cases, by what the phone can do (the settings' "Free memory for iOS" is MemoryCleaner, its pairing is the
 * Wireless debugging row's WirelessAdb): memory tight and the clean-up loop off and available (before Android 14, or paired) offers
 * to turn it on; tight and it needs a pairing that is not there recommends the pairing; the loop already on, or memory not tight,
 * says nothing.
 */
final class StartMemory {
    private StartMemory() {}

    enum Hint { NONE, TURN_ON, PAIR }

    /** Memory is tight for a start that takes @need bytes: the rule of LowMemory.askBeforeStart (an unread @avail is not tight). */
    static boolean tight(long avail, long need) {
        return LowMemory.isShort(avail, need);
    }

    /**
     * @tight memory is tight now
     * @loopOn "Free memory for iOS" is on (MemoryCleaner.enabled)
     * @canFree it can be turned on (MemoryCleaner.supported: Android 13 or older, or paired)
     * @canPair the phone has the pairing at all (WirelessAdb.supported)
     */
    static Hint hint(boolean tight, boolean loopOn, boolean canFree, boolean canPair) {
        if (!tight || loopOn) {
            return Hint.NONE;
        }
        if (canFree) {
            return Hint.TURN_ON;
        }
        return canPair ? Hint.PAIR : Hint.NONE;
    }

    static String line(Hint h) {
        switch (h) {
            case TURN_ON:
                return Texts.get(R.string.start_memory_low_body);
            case PAIR:
                return Texts.get(R.string.start_memory_pair_body);
            default:
                return "";
        }
    }

    /** What the line says after its button was used. */
    static String turnedOn() {
        return Texts.get(R.string.start_memory_turned_on_body);
    }

    static String title(HostedSystem s) {
        return Texts.get(R.string.rooted_start_title, s.name);
    }

    /** The one plain sentence under the title: where the system runs (the words the home page's Details already use). */
    static String sentence(HostedSystem s, boolean rooted) {
        return Texts.get(rooted ? R.string.start_memory_sentence_rooted : R.string.start_memory_sentence_rootless, s.name);
    }
}
