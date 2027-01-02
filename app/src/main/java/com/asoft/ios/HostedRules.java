package com.asoft.ios;

/**
 * Two small rules of the hosted mode that hold for both systems and are more than a line of the service: when a start that has
 * drawn nothing yet counts as running anyway, and how the "one at a time" refusal is worded. Pure, so a JVM test pins them
 * (HostedRulesTest); HostedService and the panels ask.
 */
final class HostedRules {
    private HostedRules() {}

    /**
     * A system other than iOS 27 whose xnuhost has lived this long without a first picture counts as running, in ms: the
     * panels then say Running instead of Starting for good. macOS draws its desktop (the engine's "ready" file comes, and
     * the state turns to running by that), so this is a late fallback for a boot that never gets there, not the rule that
     * makes a run running: five minutes is longer than any start measured on the S25.
     */
    static final long LATE_RUNNING_MS = 5 * 60_000L;

    /**
     * Whether a run that is still starting counts as running because it has lived long enough without a picture. iOS 27 never
     * does: its panel keeps saying Starting until the first picture (a start that stalls is a start that stalls).
     */
    static boolean countsAsRunning(HostedSystem s, boolean sawFirstPicture, boolean starting, long aliveMs) {
        return !s.ios27() && !sawFirstPicture && starting && aliveMs >= LATE_RUNNING_MS;
    }

    /**
     * The start of the refusal "Only one ... at a time": iOS when every system in it is an iOS, "system" when macOS or watchOS is
     * the one started or the one that runs. @started is the system the start is for; @running is the hosted system that runs now, null
     * when it is another kind of guest or a setup.
     */
    static String onlyOne(HostedSystem started, HostedSystem running) {
        boolean other = started == HostedSystem.MACOS || running == HostedSystem.MACOS
                || started == HostedSystem.WATCHOS || running == HostedSystem.WATCHOS
                || started == HostedSystem.VISIONOS || running == HostedSystem.VISIONOS;
        return Texts.get(other ? R.string.hosted_rules_only_one_system : R.string.hosted_rules_only_one_ios);
    }
}
