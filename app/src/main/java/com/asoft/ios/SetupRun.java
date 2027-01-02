package com.asoft.ios;

import java.util.Locale;

/**
 * What the setup's ring page says (DESIGN.md "Setup"): a title, what the setup does now, how much is left (only when the code
 * knows it), the ring's fill, and the one button. A stall (no internet, waiting for Wi-Fi, paused, held for heat, stopped by an
 * error) is a title, what will happen, and the one button. Pure: no Android, so SetupRunTest covers it; SetupRunPage draws it
 * from SetupService.state and the step lists (SetupState.Plan). The sentences are the ones the setup screens already used.
 */
final class SetupRun {
    private SetupRun() {}

    /** What the page is told. */
    static final class Input {
        /** "iOS 27", "iOS 16", "iOS 26", "watchOS" or "iOS 26 and watchOS". */
        String name = "";
        boolean running, paused, held, waitingForNetwork, waitingForWifi, pauseAfter;
        String holdNote, error, text = "";
        /** The step's percent, -1 for none. */
        int pct = -1;
        /** 1-based place of the step that runs among m steps; 0 when the list is not known. */
        int n, m;
        /** The download: bytes got of size, and its speed in MB/s (0 when it is not running). */
        long got, size;
        double mbps;
        /** The primary button's word from the setup's own logic (PauseAfter.label): null defaults to Pause. */
        String buttonWord;
    }

    /** What the page shows. */
    static final class Model {
        String title = "", now = "", left = "", button = "", centre = "";
        /** Ring fill in parts, 0 to 10. */
        float ring;
        /** The state is a stall: its button is the white capsule; while it works the button is the quiet outline. */
        boolean stall;
        /** The download waits for Wi-Fi because the user's switch says so: the page offers mobile data right there. */
        boolean wifiWait;
    }

    static Model of(Input in) {
        Model m = new Model();
        float overall = in.m > 0 ? Math.min(1f, (Math.max(0, in.n - 1) + Math.max(0, in.pct) / 100f) / in.m) : 0f;
        m.ring = overall * SetupRing.PARTS;
        int percent = Math.round(overall * 100);
        m.centre = in.m > 0 ? percent + "%" : "";
        if (!in.running && in.error != null) {
            m.title = Texts.get(R.string.setup_run_stopped_title);
            m.now = in.error;
            m.button = Texts.get(R.string.common_try_again);
            m.stall = true;
            m.centre = in.m > 0 ? percent + "%" : "";
            return m;
        }
        if (in.running && in.waitingForNetwork) {
            m.title = Texts.get(R.string.setup_run_no_internet_title);
            m.now = Texts.get(R.string.setup_run_no_internet_body);
            m.stall = true;
            m.centre = Texts.get(R.string.setup_run_waiting_status);
        } else if (in.running && in.waitingForWifi) {
            m.title = Texts.get(R.string.setup_run_waiting_wifi_title);
            m.now = Texts.get(R.string.setup_run_waiting_wifi_body);
            m.stall = true;
            m.wifiWait = true;
            m.centre = Texts.get(R.string.setup_run_waiting_status);
        } else if (in.running && in.held) {
            m.title = Texts.get(R.string.setup_run_on_hold_title);
            m.now = in.holdNote != null ? in.holdNote
                    : Texts.get(in.paused ? R.string.setup_run_paused_sentence : R.string.setup_run_hot_body);
            m.stall = true;
            m.centre = Texts.get(R.string.setup_hosted_paused_status);
        } else if (in.running && in.paused) {
            m.title = Texts.get(R.string.setup_hosted_paused_status);
            m.now = Texts.get(R.string.setup_run_paused_body);
            m.stall = true;
            m.centre = Texts.get(R.string.setup_hosted_paused_status);
        } else {
            m.title = Texts.get(R.string.setup_run_getting_title, in.name);
            m.now = in.pauseAfter ? PauseAfter.pendingText()
                    : in.text == null || in.text.isEmpty() ? Texts.get(R.string.setup_run_working_status) : in.text;
            if (in.size > 0 && in.mbps > 0) {
                m.left = Texts.get(R.string.setup_run_download_left_status, gb(in.got), gb(in.size), minutes((in.size - in.got) / 1e6 / in.mbps));
            } else if (in.m > 0) {
                m.left = Texts.get(R.string.setup_run_step_of_status, in.n, in.m);
            }
        }
        m.button = in.buttonWord != null ? in.buttonWord : PauseAfter.pause();
        return m;
    }

    static String gb(long b) {
        return b >= 1e9 ? String.format(Locale.ROOT, "%.1f GB", b / 1e9)
                : b >= 1e6 ? String.format(Locale.ROOT, "%.0f MB", b / 1e6) : String.format(Locale.ROOT, "%.0f KB", b / 1e3);
    }

    /** "less than a minute", "40 min", "1 h 5 min". */
    static String minutes(double s) {
        if (s < 60) {
            return Texts.get(R.string.setup_run_a_minute);
        }
        long m = Math.round(s / 60);
        return m < 60 ? Texts.get(R.string.setup_time_minutes, m) : Texts.get(R.string.setup_time_hours_minutes, m / 60, m % 60);
    }

    /** The part of the ring that is filled by @value (0 to 10 parts) for part @i: 0 to 1. */
    static float partShare(float value, int i) {
        return Math.max(0f, Math.min(1f, value - i));
    }
}
