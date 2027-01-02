package com.asoft.ios;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * How far a system's setup is, in the words the home screen and the setup page share: "step 3 of 12, 42%" while it
 * runs, "Set up, 6.4 GB, 12 Nov" when it is there. The wording is plain functions (SetupStateTest); what feeds it
 * (the step lists, the marks of the steps done, the service's current step) is read from PhoneSetupHosted and SetupService.
 */
final class SetupState {
    private SetupState() {}

    /** The steps of the setup that is running now: keys in order, with a done test; null when none runs for it. */
    static final class Plan {
        final List<String> keys = new ArrayList<>();
        Predicate<String> done = k -> false;
        /** The key of the step that runs now ("" between steps). */
        String current = "";
    }

    /**
     * 1-based place of the step that runs: that of @current when it is in @keys, else the first one not done (all done: the
     * last). 0 for an empty list.
     */
    static int place(List<String> keys, Predicate<String> done, String current) {
        if (keys.isEmpty()) {
            return 0;
        }
        int at = keys.indexOf(current);
        if (at >= 0) {
            return at + 1;
        }
        for (int i = 0; i < keys.size(); i++) {
            if (!done.test(keys.get(i))) {
                return i + 1;
            }
        }
        return keys.size();
    }

    /** "step 3 of 12, 42%": the percent only when there is one (@pct below 0: none). */
    static String progress(int n, int m, int pct) {
        return pct >= 0 ? Texts.get(R.string.setup_state_progress_pct, n, m, pct)
                : Texts.get(R.string.setup_state_progress, n, m);
    }

    /** What a running setup of one system says, for @plan, or null when no step list is known. */
    static String progress(Plan plan, int pct) {
        if (plan == null || plan.keys.isEmpty()) {
            return null;
        }
        return progress(place(plan.keys, plan.done, plan.current), plan.keys.size(), pct);
    }

    /** "12.3 GB", "450 MB". */
    static String size(long bytes) {
        return bytes >= 1e9 ? String.format(Locale.ROOT, "%.1f GB", bytes / 1e9)
                : String.format(Locale.ROOT, "%.0f MB", Math.max(1, bytes / 1e6));
    }

    /** The state line of a system on the setup page; @progress is progress(), @size and @date may be empty. */
    static String line(boolean installed, boolean running, boolean paused, String progress, String size, String date) {
        if (running) {
            String state = Texts.get(paused ? R.string.setup_hosted_paused_status : R.string.hosted_panel_setting_up_status);
            return progress == null || progress.isEmpty() ? state
                    : Texts.get(R.string.hosted_panel_setting_up_progress_status, state, progress);
        }
        if (installed) {
            boolean hasSize = size != null && !size.isEmpty();
            boolean hasDate = date != null && !date.isEmpty();
            if (hasSize && hasDate) {
                return Texts.get(R.string.setup_state_installed_size_date, size, date);
            }
            if (hasSize) {
                return Texts.get(R.string.setup_state_installed_one, size);
            }
            if (hasDate) {
                return Texts.get(R.string.setup_state_installed_one, date);
            }
            return Texts.get(R.string.setup_state_installed);
        }
        return progress != null && !progress.isEmpty() ? Texts.get(R.string.setup_state_stopped_at, progress)
                : Texts.get(R.string.setup_state_not_set_up);
    }

    /** "12 Nov" of a file's time, "" without one. */
    static String day(long millis) {
        if (millis <= 0) {
            return "";
        }
        java.time.LocalDate d = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        String[] months = Texts.get(R.string.common_short_months).split(",", -1);
        int m = d.getMonthValue() - 1;
        String month = months.length == 12 && !months[m].isEmpty()
                ? months[m] : d.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH);
        return Texts.get(R.string.setup_state_day, d.getDayOfMonth(), month);
    }

    // -- what feeds it

    /**
     * The plan of iOS 27's image set (PhoneSetupHosted), or null when the service does not run it (@stopped: or one begun
     * and stopped is left). Its keys are "hosted27:" and a step of PhoneSetupHosted.STEPS, the ids the service reports.
     */
    static Plan planHosted(Context c, boolean stopped) {
        return planHosted(c, HostedSystem.IOS27, stopped);
    }

    /** The same for @system's setup (macOS's keys are "hostedmac:" and the same steps). */
    static Plan planHosted(Context c, HostedSystem system, boolean stopped) {
        SetupService.State s = SetupService.state;
        boolean running = s.running && system.id.equals(s.target);
        if (!running && !(stopped && PhoneSetupHosted.started(c, system))) {
            return null;
        }
        Plan p = new Plan();
        for (String[] st : HostedSetupWords.steps(system, null)) {
            p.keys.add(system.id + ":" + st[0]);
        }
        p.done = k -> PhoneSetupHosted.done(c, system, k.substring(k.indexOf(':') + 1));
        p.current = running ? s.step : "";
        return p;
    }

    /** The home panel's and the setup page's progress text of iOS 27's running setup: "step 2 of 4, 42%", else null. */
    static String runningHosted(Context c) {
        return runningHosted(c, HostedSystem.IOS27);
    }

    static String runningHosted(Context c, HostedSystem system) {
        if (SetupService.hostedUpdate()) {
            // an update of a finished set makes two or three of its steps again: there is no "step n of 8" to say
            return null;
        }
        return progress(planHosted(c, system, false), SetupService.state.pct);
    }

}
