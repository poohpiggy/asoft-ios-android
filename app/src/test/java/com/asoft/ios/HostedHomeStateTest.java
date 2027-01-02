package com.asoft.ios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.asoft.ios.HostedHomeState.Action;
import com.asoft.ios.HostedHomeState.Facts;
import com.asoft.ios.HostedHomeState.State;

/** What macOS's home entry says and does for each situation (HostedHomeState), and how SystemLine words it. */
public class HostedHomeStateTest {
    private static HostedSetupHome.Facts setupFacts() {
        HostedSetupHome.Facts f = new HostedSetupHome.Facts();
        f.system = HostedSystem.MACOS;
        f.imageProblem = HostedSetupText.NOTHING + ": there is no image folder";
        return f;
    }

    private static Facts checked() {
        Facts f = new Facts();
        f.checked = true;
        f.setWhole = true;
        f.imageName = "macOS 27";
        f.imageBytes = 20L << 30;
        return f;
    }

    private static SystemLine words(State s) {
        return SystemLine.of(s.kind, "macOS", s.line, s.button, 0, true, s.turnOff);
    }

    @Test
    public void noSetIsNotThereAndTheButtonGetsIt() {
        Facts f = checked();
        f.setWhole = false;
        f.setup = HostedSetupHome.line(setupFacts());
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.NOT_THERE, s.kind);
        assertEquals(Action.OPEN_SETUP, s.action);
        assertFalse(s.present);
        assertEquals("Get macOS", words(s).button);
        assertEquals("Not on this phone yet", words(s).text());
    }

    @Test
    public void aSetupThatRunsShowsHowFarAndOpensItsPage() {
        HostedSetupHome.Facts sf = setupFacts();
        sf.running = true;
        sf.progress = "step 3 of 8, 42%";
        Facts f = checked();
        f.setWhole = false;
        f.setup = HostedSetupHome.line(sf);
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.SETTING_UP, s.kind);
        assertEquals(Action.OPEN_SETUP, s.action);
        assertEquals("Show", s.button);
        assertTrue(s.line.contains("step 3 of 8"));
    }

    @Test
    public void aSetupThatStoppedOrWasBegunKeepsItsOwnWordsAndResumes() {
        HostedSetupHome.Facts sf = setupFacts();
        sf.started = true;
        Facts f = checked();
        f.setWhole = false;
        f.setup = HostedSetupHome.line(sf);
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.SETTING_UP, s.kind);
        assertEquals("Resume", s.button);
        assertEquals("The setup is not finished", s.line);
        sf.error = "No room left on this phone.";
        f.setup = HostedSetupHome.line(sf);
        s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.SETTING_UP, s.kind);
        assertEquals("Show", s.button);
        assertTrue(s.line.startsWith("The setup stopped"));
    }

    @Test
    public void aPhoneTheGateRefusesGetsTheGatesWordsAndAWayToAskAgain() {
        HostedSetupHome.Facts sf = setupFacts();
        sf.gate = "macOS needs an Adreno GPU; this one has a Mali GPU.\nSecond reason.";
        Facts f = checked();
        f.setWhole = false;
        f.gate = sf.gate;
        f.setup = HostedSetupHome.line(sf);
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.NOT_READY, s.kind);
        assertEquals(Action.RECHECK, s.action);
        assertEquals("macOS needs an Adreno GPU; this one has a Mali GPU.", s.line);
        assertEquals(sf.gate, s.full);
        assertEquals("Check again", s.button);
        assertEquals("Not ready · macOS needs an Adreno GPU; this one has a Mali GPU.", words(s).text());
    }

    @Test
    public void aWholeSetOnARefusedPhoneIsNotReadyWithTheGatesWordsToo() {
        Facts f = checked();
        f.gate = "macOS needs an Adreno GPU; this one has a Mali GPU.";
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.NOT_READY, s.kind);
        assertFalse(s.ready);
        assertEquals(Action.RECHECK, s.action);
        assertEquals(f.gate, s.line);
        assertTrue(s.present);
    }

    @Test
    public void aFolderThatIsNotAWholeSetSaysWhereItGoes() {
        Facts f = checked();
        f.setWhole = false;
        f.imageProblem = "the manifest is missing";
        f.imageFolder = "/data/files/hostedmac/image";
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.NOT_READY, s.kind);
        assertTrue(s.full.contains("/data/files/hostedmac/image"));
        assertTrue(s.line.startsWith("The macOS image set is not whole"));
        assertFalse(s.present);
    }

    @Test
    public void aMissingEngineIsSaidInTheLine() {
        Facts f = checked();
        f.engine = false;
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.NOT_READY, s.kind);
        assertEquals(HostedHomeState.engineMissing(), s.line);
    }

    @Test
    public void aWholeSetOnAnAllowedPhoneIsReadyAndStartAsks() {
        Facts f = checked();
        f.dataBytes = 3L << 30;
        f.freeBytes = 50L << 30;
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.READY, s.kind);
        assertEquals(Action.START, s.action);
        assertTrue(s.ready && s.present);
        assertEquals("Start macOS", words(s).button);
        assertTrue(s.full.contains("with root"));
        assertTrue(s.full.contains("without"));
    }

    @Test
    public void whileTheFirstCheckRunsItIsCheckingWithNoAction() {
        Facts f = new Facts();
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.CHECKING, s.kind);
        assertEquals(Action.NONE, s.action);
        assertFalse(s.present);
        f.hadPicture = true;
        assertTrue(HostedHomeState.decide(f).present);
    }

    @Test
    public void aStartThatDidNotRunIsFailedWithItsFirstLineAndTheRestInDetails() {
        Facts f = checked();
        f.startError = "xnuhost exited with 9\nthe second line\nthe third line";
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.FAILED, s.kind);
        assertEquals(Action.START, s.action);
        assertEquals("xnuhost exited with 9", s.line);
        assertTrue(s.full.contains("Did not run: xnuhost exited with 9\nthe second line"));
        assertFalse(s.full.contains("the third line"));
    }

    @Test
    public void anUpdateForAWholeSetComesBeforeTheStartAsIos27s() {
        Facts f = checked();
        f.updateLine = "About a minute. Your Mac's data stays.";
        f.updateText = "macOS needs a short update before it starts.";
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.UPDATE, s.kind);
        assertEquals(Action.UPDATE, s.action);
        assertEquals(HostedUpdate.BUTTON, s.button);
        assertFalse(s.ready);
        assertTrue(s.present);
        assertEquals("About a minute.", s.line);
        assertTrue(s.full.startsWith("macOS needs a short update before it starts."));
        // what the last start said stays under it (the starts refuse with the same words)
        f.startError = "macOS needs a short update first: its panel on the home screen has Update.";
        s = HostedHomeState.decide(f);
        assertEquals(Action.UPDATE, s.action);
        assertTrue(s.full.contains("Did not run: macOS needs a short update first"));
        // the phone's gate and a set that is not whole come first: no update is offered for a set that cannot start anyway
        f.gate = "This phone's GPU is not one the engine drives.";
        s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.NOT_READY, s.kind);
        assertEquals(Action.RECHECK, s.action);
    }

    @Test
    public void aRunThatIsUpOpensItsScreenAndCanBeTurnedOff() {
        Facts f = checked();
        f.up = true;
        f.dataBytes = 3L << 30;
        f.freeBytes = 50L << 30;
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.RUNNING, s.kind);
        assertEquals(Action.OPEN_SCREEN, s.action);
        assertEquals("Open", s.button);
        assertTrue(s.turnOff && s.present);
        assertEquals(SystemLine.Link.TURN_OFF, words(s).link);
        // a running Mac keeps its size in Details, the line is the time it has run
        assertEquals("", s.line);
        assertTrue(s.full.startsWith("Data 3.2 GB"));
    }

    @Test
    public void aRunThatIsLowOnRoomSaysSoInMacOSsWordsNotIOSs() {
        Facts f = checked();
        f.up = true;
        f.dataBytes = 3L << 30;
        f.freeBytes = 200_000_000L;
        State s = HostedHomeState.decide(f);
        assertTrue(s.line.startsWith("Low on room"));
        assertTrue(s.line.contains("macOS"));
        assertFalse(s.line.contains("iOS"));
    }

    @Test
    public void aStartAndAStopHaveTheirOwnLinesAndOnlyTheStartCanBeTurnedOff() {
        Facts f = checked();
        f.up = true;
        f.starting = true;
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.STARTING, s.kind);
        assertEquals(HostedHomeState.bootingLine(HostedSystem.MACOS), s.line);
        assertTrue(s.turnOff);
        assertTrue(s.full.contains("log"));
        f.starting = false;
        f.stopping = true;
        s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.STOPPING, s.kind);
        assertEquals(HostedHomeState.stoppingLine(HostedSystem.MACOS), s.line);
        assertFalse(s.turnOff);
    }

    @Test
    public void aRunThatIsUpWinsOverTheSetupsLine() {
        HostedSetupHome.Facts sf = setupFacts();
        sf.running = true;
        Facts f = checked();
        f.up = true;
        f.setup = HostedSetupHome.line(sf);
        assertEquals(SystemLine.Kind.RUNNING, HostedHomeState.decide(f).kind);
    }

    @Test
    public void aBuildWithoutASetupPlanOnlyHoldsItsPlace() {
        HostedSetupHome.Facts sf = setupFacts();
        sf.noPlan = true;
        Facts f = checked();
        f.setWhole = false;
        f.setup = HostedSetupHome.line(sf);
        State s = HostedHomeState.decide(f);
        assertEquals(SystemLine.Kind.UNAVAILABLE, s.kind);
        assertEquals(Action.NONE, s.action);
        assertFalse(words(s).hasButton);
    }

    @Test
    public void aStandingCrashStopsTheCardWithItsCauseAndKeepsStart() {
        for (HostedSystem sys : new HostedSystem[] {HostedSystem.MACOS, HostedSystem.IOS16, HostedSystem.WATCHOS}) {
            Facts f = checked();
            f.system = sys;
            f.crashCause = "kernel panic: bad thing\nsecond line";
            State s = HostedHomeState.decide(f);
            assertEquals(SystemLine.Kind.STOPPED, s.kind);
            assertEquals(HostedHomeState.crashLine(f.crashCause), s.line);
            assertEquals(CrashText.shortCause(f.crashCause), s.line);
            assertEquals(Action.START, s.action);
            assertTrue(s.ready);
        }
    }

    @Test
    public void noCrashLeavesTheStateAsItWas() {
        Facts f = checked();
        assertEquals(SystemLine.Kind.READY, HostedHomeState.decide(f).kind);
        f.crashCause = "x";
        f.updateLine = "A newer kernel is ready to make.";
        f.updateText = "text";
        // an update waiting comes before the start, as iOS 27's does (the crash does not hide it)
        assertEquals(SystemLine.Kind.UPDATE, HostedHomeState.decide(f).kind);
        f = checked();
        f.crashCause = "x";
        f.gate = "This phone cannot run it.";
        assertEquals(SystemLine.Kind.NOT_READY, HostedHomeState.decide(f).kind);
    }

    @Test
    public void aRunThatIsUpIgnoresTheCrashOfAnEarlierOne() {
        Facts f = checked();
        f.up = true;
        f.crashCause = "x";
        assertEquals(SystemLine.Kind.RUNNING, HostedHomeState.decide(f).kind);
    }

    @Test
    public void theReportRowIsIos27sWord() {
        assertEquals("Report this crash", HostedHomeState.reportCrash());
    }
}
