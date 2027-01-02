package com.asoft.ios;

import java.util.ArrayList;
import java.util.List;

/**
 * The words about Android's child process limit (HostedPhantom) that more than one place says: the home panel's warning, the
 * refusal of a start, the screen with the steps (HostedLimitActivity), the warning of a phone where the limit cannot be lifted,
 * the dialog that asks before the app changes two settings, and the end of a run that Android cut. Plain functions, so a JVM
 * test pins them (HostedPhantomTest); no Android in here.
 */
final class HostedLimitText {
    private HostedLimitText() {}

    /** The way out, short, for the end of a report. */
    static final String HOW_TO_LIFT_SHORT = "Developer options > \"Disable child process restrictions\" (Android 14 and later) lifts it,"
            + " and Start on the home screen shows the other ways.";

    /** What the limit is and why @s meets it, and why the app starts @s only once it sees the limit lifted. */
    static String why(HostedSystem s) {
        return Texts.get(s.ios27() ? R.string.hosted_limit_why_ios27 : R.string.hosted_limit_why_other,
                s.name, s.taskProcesses, HostedPhantom.ANDROID_DEFAULT);
    }

    /**
     * The warning of a phone where the limit cannot be lifted, before the start it allows: what Android does there and when, by
     * what was measured (a Galaxy S25 with the limit on, 2026-11-23: the cut at leaving the app 60 s after Start, and no cut at
     * leaving after Android's first pass over the app's processes, which came 4 min 7 s after that start).
     */
    static String warning(HostedSystem s) {
        return Texts.get(s.ios27() ? R.string.hosted_limit_warning_ios27 : R.string.hosted_limit_warning_other,
                s.name, s.taskProcesses, HostedPhantom.ANDROID_DEFAULT);
    }

    /** The heading over {@link #warningAdvice} and the button under it. */
    static String warningHead() {
        return Texts.get(R.string.hosted_limit_warning_head);
    }

    static String startAnyway(HostedSystem s) {
        return Texts.get(R.string.hosted_limit_start_anyway_button, s.name);
    }

    /**
     * What to do about it, as the warning's list. The ten minutes are the boot (the guest starts tasks for its first few minutes)
     * and one of Android's five-minute passes after it: a reckoning from the mechanism, not a measured number. Whether the small
     * window counts as leaving was not measured.
     */
    static String warningAdvice(HostedSystem s) {
        return Texts.get(R.string.hosted_limit_warning_advice, s.name, s.shortName);
    }

    /** After a cut on a phone where the limit cannot be lifted, in place of {@link #HOW_TO_LIFT_SHORT}: there is no way out to name. */
    static String cannotLiftShort(HostedSystem s) {
        return "It cannot be lifted on this phone (its administrator blocks Developer options), so Android ends"
                + " " + s.name + " this way when the app leaves the screen, as the warning before Start says.";
    }

    /** The panel's warning line under a phone that passes the gate; null when the limit is no concern. */
    static String panelWarning(HostedPhantom.State st, HostedSystem s) {
        if (st == HostedPhantom.State.IN_FORCE) {
            return Texts.get(R.string.hosted_limit_panel_warning_in_force, s.name);
        }
        if (st == HostedPhantom.State.ASSUMED_ON) {
            return Texts.get(R.string.hosted_limit_panel_warning_assumed, s.name);
        }
        if (st == HostedPhantom.State.CANNOT_LIFT) {
            return Texts.get(R.string.hosted_limit_panel_warning_cannot_lift, s.name);
        }
        return null;
    }

    /** As {@link #refusal(HostedPhantom.State, boolean, HostedSystem)} for a start that did not come from the warning. */
    static String refusal(HostedPhantom.State st, HostedSystem s) {
        return refusal(st, false, s);
    }

    /**
     * Why a start of @s did not happen, for the toast and the service's log; null when the limit is no obstacle. @warned: the
     * start was asked for from the warning on the limit's screen (HostedPhantom.mayStart).
     */
    static String refusal(HostedPhantom.State st, boolean warned, HostedSystem s) {
        if (st == HostedPhantom.State.IN_FORCE) {
            return Texts.get(R.string.hosted_limit_refusal_in_force, s.name);
        }
        if (st == HostedPhantom.State.ASSUMED_ON) {
            return Texts.get(R.string.hosted_limit_refusal_assumed);
        }
        if (st == HostedPhantom.State.CANNOT_LIFT && !warned) {
            return Texts.get(R.string.hosted_limit_refusal_cannot_lift, s.name);
        }
        return null;
    }

    /** The screen's heading. */
    static String headline(HostedPhantom.State s) {
        return Texts.get(s == HostedPhantom.State.IN_FORCE ? R.string.hosted_limit_headline_in_force
                : s == HostedPhantom.State.ASSUMED_ON ? R.string.hosted_limit_headline_assumed
                : s == HostedPhantom.State.CANNOT_LIFT ? R.string.hosted_limit_headline_cannot_lift
                : R.string.hosted_limit_headline_lifted);
    }

    /** The monitor flag as the app read it, in the words of this Android (the switch where there is one, else the setting). */
    private static String flagWords(HostedPhantom.Reading r) {
        String f = r.monitorInForce();
        String notSet = Texts.get(R.string.hosted_limit_not_set);
        switch (HostedPhantom.waysFor(r.sdk)) {
            case DEVELOPER_SWITCH:
                if (r.settingDecides()) {
                    // Android reads the setting before the switch's property: a setting that is there decides, whatever the switch says
                    return Texts.get(R.string.hosted_limit_flag_setting_decides, HostedPhantom.FLAG, f);
                }
                // the switch ON means the limit is lifted (the property reads "false"): never say "the switch is off" for the flag
                String state = Texts.get(f == null ? R.string.hosted_limit_flag_switch_not_on
                        : f.equals("false") ? R.string.hosted_limit_flag_switch_on : R.string.hosted_limit_flag_switch_off);
                return Texts.get(R.string.hosted_limit_flag_dev_switch, state);
            case NUMBER_BY_ADB:
                return Texts.get(R.string.hosted_limit_flag_android12, HostedPhantom.FLAG, f == null ? notSet : f);
            default:
                return Texts.get(R.string.hosted_limit_flag_setting, HostedPhantom.FLAG, f == null ? notSet : f);
        }
    }

    /** What the app found, in a line under the heading, in the words of @sys. */
    static String finding(HostedPhantom.State st, HostedPhantom.Reading r, HostedSystem sys) {
        switch (st) {
            case IN_FORCE:
                return Texts.get(r.maxRead && r.max < 0 ? R.string.hosted_limit_finding_in_force_default : R.string.hosted_limit_finding_in_force,
                        r.limit(), flagWords(r));
            case ASSUMED_ON:
                return Texts.get(R.string.hosted_limit_finding_assumed, flagWords(r), pairingNow(r.paired, r.adbFailure));
            case CANNOT_LIFT:
                return Texts.get(R.string.hosted_limit_finding_cannot_lift);
            case LIFTED:
                return Texts.get(R.string.hosted_limit_finding_lifted, r.limit(), sys.name);
            case MONITOR_OFF:
                return Texts.get(R.string.hosted_limit_finding_monitor_off, flagWords(r));
            case SKIPPED:
                return "Not checked: dev-gate.txt names \"phantom\".";
            default:
                return Texts.get(R.string.hosted_limit_finding_no_limit);
        }
    }

    /**
     * What the app read, in one line for the log. A value the app's own read did not give and adb's did says "only through adb":
     * on such a phone an app cannot read it itself.
     */
    static String readSummary(HostedPhantom.Reading r) {
        return "setting " + (r.monitor == null ? "not set" : r.monitor + (r.monitorViaAdb ? " (only through adb)" : ""))
                + ", switch property " + (r.property == null ? "not set" : r.property + (r.propertyViaAdb ? " (only through adb)" : ""))
                + ", number " + (!r.maxRead ? "not read" : r.max < 0 ? "not set" : String.valueOf(r.max))
                + (r.devBlocked ? ", developer options blocked" : "");
    }

    /**
     * Under the Settings steps of an Android with the switch, while the app does not see the limit lifted: some phones do not let an
     * app read the switch, and Wireless debugging reads it.
     */
    static String switchUnseenNote() {
        return Texts.get(R.string.hosted_limit_switch_unseen_note);
    }

    /**
     * Under the steps: what switches it back. Settings' own code does that when Developer options are turned off (Android 14 to 17,
     * PhantomProcessPreferenceController.onDeveloperOptionsSwitchDisabled), and the next Start then finds the limit on again.
     */
    static String switchResetNote() {
        return Texts.get(R.string.hosted_limit_switch_reset_note);
    }

    /** The numbered steps of the Settings way for this Android; empty where there is no switch (Android 12 and 13). */
    static List<String> settingsSteps(int sdk) {
        List<String> steps = new ArrayList<>();
        if (sdk >= HostedPhantom.SWITCH_SDK) {
            steps.add(Texts.get(R.string.hosted_limit_step_1));
            steps.add(Texts.get(R.string.hosted_limit_step_2));
            steps.add(Texts.get(R.string.hosted_limit_step_3));
        }
        return steps;
    }

    /** The paragraph for an Android with no switch: the computer's adb, and the app's own way below. */
    static String noSwitchNote(int sdk) {
        if (sdk < HostedPhantom.FLAG_SDK) {
            // Android 12 has no monitor flag: only the number counts, and an app can read that only through adb
            return Texts.get(R.string.hosted_limit_no_switch_android12,
                    HostedPhantom.MAX_NAMESPACE, HostedPhantom.MAX_KEY, HostedPhantom.LIFTED_MAX);
        }
        return Texts.get(R.string.hosted_limit_no_switch_other, sdk >= 33 ? "13" : "12L", HostedPhantom.FLAG);
    }

    /** The button of the app's own way, by whether the pairing is there. */
    static String liftButton(boolean paired) {
        return Texts.get(paired ? R.string.hosted_limit_lift_button_paired : R.string.hosted_limit_lift_button_unpaired);
    }

    /**
     * How the app stands with Wireless debugging, in the one wording the screen uses wherever it says so: not paired; paired but out
     * of reach now (@unreachable, a phrase from HostedAdbReach: Wi-Fi off, Wireless debugging off, its port not found); paired with
     * nothing known against it. Starts with "this app" (the lift offer capitalises it).
     */
    static String pairingNow(boolean paired, String unreachable) {
        if (!paired) {
            return Texts.get(R.string.hosted_limit_pairing_not_paired);
        }
        if (unreachable != null) {
            return Texts.get(R.string.hosted_limit_pairing_unreachable, unreachable);
        }
        return Texts.get(R.string.hosted_limit_pairing_unread);
    }

    /** What the way through Wireless debugging is, under its button; @unreachable: why a paired app cannot reach it now (null: not known to be out of reach). */
    static String liftOffer(boolean paired, String unreachable) {
        if (!paired) {
            return Texts.get(R.string.hosted_limit_lift_offer_unpaired);
        }
        if (unreachable != null) {
            String s = pairingNow(true, unreachable);
            String cap = s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
            return Texts.get(R.string.hosted_limit_lift_offer_unreachable, cap);
        }
        return Texts.get(R.string.hosted_limit_lift_offer_paired);
    }

    /**
     * The dialog before the app changes anything: exactly the two settings with what they are now and what they become, what
     * that does, and the two ways back. @before is what adb read just now.
     */
    static String confirmBody(HostedPhantom.AdbRead before) {
        return confirmBody(before, false);
    }

    /** As above; @appliedEarlier: the app lifted the limit before and has not undone it, so Undo goes back to the values from before that. */
    static String confirmBody(HostedPhantom.AdbRead before, boolean appliedEarlier) {
        String max = before.max < 0
                ? Texts.get(R.string.hosted_limit_confirm_max_not_set, HostedPhantom.ANDROID_DEFAULT)
                : String.valueOf(before.max);
        String prefix = appliedEarlier ? Texts.get(R.string.hosted_limit_confirm_earlier_prefix) : "";
        String monitor = before.monitor == null ? Texts.get(R.string.hosted_limit_not_set) : before.monitor;
        return Texts.get(R.string.hosted_limit_confirm_body, prefix, HostedPhantom.MAX_NAMESPACE, HostedPhantom.MAX_KEY,
                max, HostedPhantom.LIFTED_MAX, HostedPhantom.FLAG, monitor);
    }

    static String confirmTitle() {
        return Texts.get(R.string.hosted_limit_confirm_title);
    }

    /** The result of a lift, after the read that checks it. */
    static String liftResult(boolean lifted, String error) {
        if (error != null) {
            return Texts.get(R.string.hosted_limit_result_error, error);
        }
        return Texts.get(lifted ? R.string.hosted_limit_result_lifted : R.string.hosted_limit_result_still_on);
    }

    /** The undo's result. */
    static String undoResult(String error) {
        return error != null ? Texts.get(R.string.hosted_limit_result_error, error) : Texts.get(R.string.hosted_limit_undo_done);
    }

    /** "switch X, limit N" for a read, as the undo's message says it. */
    private static String values(HostedPhantom.AdbRead r) {
        return "switch " + (r.monitor == null ? "not set" : r.monitor) + ", limit " + (r.max < 0 ? "not set" : String.valueOf(r.max));
    }

    /** What an undo found when the settings did not hold the saved values after it. */
    static String undoMismatch(HostedPhantom.AdbRead saved, HostedPhantom.AdbRead after) {
        return "the settings did not go back: they read " + values(after) + " now, and should be " + values(saved)
                + ". The app keeps the values to go back to: tap Undo again, or put them back from a computer with adb";
    }

    /** What the screen says about a lift the app did earlier (null: it did none). */
    static String undoOffer(boolean appliedByApp) {
        return appliedByApp ? Texts.get(R.string.hosted_limit_undo_offer) : null;
    }
}
