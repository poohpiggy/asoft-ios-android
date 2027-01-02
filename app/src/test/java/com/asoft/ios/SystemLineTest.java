package com.asoft.ios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SystemLineTest {
    private static SystemLine of(SystemLine.Kind k, String text, String primary, long runMs, boolean details, boolean turnOff) {
        return SystemLine.of(k, "iOS 27", text, primary, runMs, details, turnOff);
    }

    @Test
    public void readyIsAGreenWordThenWhereItRuns() {
        SystemLine l = of(SystemLine.Kind.READY, "on this phone's own chip", "Start", 0, true, false);
        assertEquals("Ready", l.word);
        assertEquals(SystemLine.Tone.GOOD, l.tone);
        assertEquals("Ready \u00b7 on this phone's own chip", l.text());
        assertEquals("Start iOS 27", l.button);
        assertTrue(l.buttonOn);
        assertEquals(SystemLine.Link.DETAILS, l.link);
        assertEquals("Details", l.linkText);
        assertFalse(l.alsoDetails);
    }

    @Test
    public void notThereDimsTheLineAndOffersGet() {
        SystemLine l = of(SystemLine.Kind.NOT_THERE, HostedCard.getHint(), "Set up", 0, true, false);
        assertEquals("Not on this phone yet", l.text());
        assertEquals(SystemLine.Tone.PLAIN, l.tone);
        assertEquals("Get iOS 27", l.button);
        // the hint under the button is its link: a tap on it opens Details
        assertEquals("from Apple \u00b7 about an hour", l.linkText);
        assertEquals(SystemLine.Link.DETAILS, l.link);
    }

    @Test
    public void notThereWithoutADetailsSheetHasAHintButNoLink() {
        SystemLine l = of(SystemLine.Kind.NOT_THERE, "from Apple \u00b7 about 10 GB", "Set up", 0, false, false);
        assertEquals(SystemLine.Link.NONE, l.link);
        assertEquals("from Apple \u00b7 about 10 GB", l.linkText);
    }

    @Test
    public void runningShowsTheTimeAndTurnOffWithDetailsBesideIt() {
        SystemLine l = of(SystemLine.Kind.RUNNING, "", "Open", 12 * 60_000L, true, true);
        assertEquals("Running \u00b7 12 min", l.text());
        assertEquals(SystemLine.Tone.GOOD, l.tone);
        assertEquals("Open", l.button);
        assertEquals(SystemLine.Link.TURN_OFF, l.link);
        assertEquals("Turn off", l.linkText);
        assertTrue(l.alsoDetails);
    }

    @Test
    public void runningCannotBeTurnedOffWhileASetupOwnsTheEngine() {
        SystemLine l = of(SystemLine.Kind.RUNNING, "", "Open", 0, true, false);
        assertEquals("Running", l.text());
        assertEquals(SystemLine.Link.DETAILS, l.link);
        assertFalse(l.alsoDetails);
    }

    @Test
    public void aLowRoomWarningRidesOnTheRunningLine() {
        SystemLine l = of(SystemLine.Kind.RUNNING, "Low on room", "Open", 5 * 60_000L, true, true);
        assertEquals("Running \u00b7 5 min \u00b7 Low on room", l.text());
    }

    @Test
    public void startingKeepsTurnOffReachable() {
        SystemLine l = of(SystemLine.Kind.STARTING, "The first picture comes after about a minute.", "Open", 0, true, true);
        assertEquals("Starting\u2026 \u00b7 The first picture comes after about a minute.", l.text());
        assertEquals(SystemLine.Tone.PLAIN, l.tone);
        assertEquals(SystemLine.Link.TURN_OFF, l.link);
        assertTrue(l.alsoDetails);
        // while the memory check runs the button is faint
        SystemLine busy = of(SystemLine.Kind.STARTING, "Checking", "", 0, true, false);
        assertFalse(busy.buttonOn);
        assertEquals(SystemLine.Link.DETAILS, busy.link);
    }

    @Test
    public void stoppingByItselfIsRedWithAReasonAndStartAgain() {
        SystemLine l = of(SystemLine.Kind.STOPPED, "Android needed its memory.", "Start", 0, true, false);
        assertEquals("Stopped.", l.word);
        assertEquals(SystemLine.Tone.BAD, l.tone);
        assertEquals("Stopped. Android needed its memory.", l.text());
        assertEquals("Start again", l.button);
        assertEquals(SystemLine.Link.WHAT_HAPPENED, l.link);
        assertEquals("What happened", l.linkText);
        assertTrue(l.alsoDetails);
    }

    @Test
    public void aStartThatDidNotRunIsRedToo() {
        SystemLine l = of(SystemLine.Kind.FAILED, "no memory", "Start", 0, true, false);
        assertEquals(SystemLine.Tone.BAD, l.tone);
        assertEquals("Did not start. no memory", l.text());
        assertEquals("Start again", l.button);
        assertEquals(SystemLine.Link.WHAT_HAPPENED, l.link);
    }

    @Test
    public void everyOldButtonWordKeepsItsMeaning() {
        assertEquals("Show", of(SystemLine.Kind.SETTING_UP, "Setting up: step 3 of 12, 42%", "Show", 0, true, false).button);
        assertEquals("Setting up: step 3 of 12, 42%", of(SystemLine.Kind.SETTING_UP, "Setting up: step 3 of 12, 42%", "Show", 0, true, false).text());
        assertEquals("Check again", of(SystemLine.Kind.NOT_READY, "This phone is out.", "Check again", 0, true, false).button);
        assertEquals("Not ready \u00b7 This phone is out.", of(SystemLine.Kind.NOT_READY, "This phone is out.", "Check again", 0, true, false).text());
        SystemLine up = of(SystemLine.Kind.UPDATE, "The kernel is new.", HostedUpdate.BUTTON, 0, true, false);
        assertEquals(HostedUpdate.BUTTON, up.button);
        assertEquals("Update needed \u00b7 The kernel is new.", up.text());
        assertEquals("Open", of(SystemLine.Kind.STOPPING, "Saving iOS's data.", "Open", 0, true, false).button);
    }

    @Test
    public void anEarlierRunStillOnOffersStop() {
        SystemLine l = of(SystemLine.Kind.LEFTOVER, HostedLeftover.PANEL_LINE, "Start", 0, true, false);
        assertEquals(HostedLeftover.PANEL_LINE, l.text());
        assertEquals("Start iOS 27", l.button);
        assertEquals(SystemLine.Link.STOP, l.link);
        assertEquals("Stop", l.linkText);
    }

    @Test
    public void aSystemNotInThisBuildHasNoButtonAndNoLink() {
        SystemLine l = SystemLine.of(SystemLine.Kind.UNAVAILABLE, "macOS", "", "", 0, false, false);
        assertEquals("Not on this phone yet", l.text());
        assertFalse(l.hasButton);
        assertFalse(l.buttonOn);
        assertEquals(SystemLine.Link.NONE, l.link);
    }

    @Test
    public void checkingStillOffersTheStartWhichChecksAgain() {
        SystemLine l = of(SystemLine.Kind.CHECKING, "", "Start", 0, true, false);
        assertEquals("Checking\u2026", l.text());
        assertEquals("Start iOS 27", l.button);
    }

    @Test
    public void minutesReadPlainly() {
        assertEquals("under a minute", SystemLine.minutes(30_000));
        assertEquals("1 min", SystemLine.minutes(60_000));
        assertEquals("12 min", SystemLine.minutes(12 * 60_000L + 5_000));
        assertEquals("1 h 5 min", SystemLine.minutes(65 * 60_000L));
    }
}
