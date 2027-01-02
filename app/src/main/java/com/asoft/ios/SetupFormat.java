package com.asoft.ios;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** Words and small parts the setup screens share (sizes, times, the buttons under a failed step's line). */
final class SetupFormat {
    private SetupFormat() {}

    /**
     * Share log and Report on GitHub for the record @id gives (a failed step's), added to @to; hidden until the
     * screen shows it.
     */
    static View logButtons(Activity a, LinearLayout to, java.util.function.Supplier<String> id) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView share = Ui.link(a, a.getString(R.string.record_notice_share_link), Ui.LINK, v -> {
            CrashReport.Record r = CrashReport.find(a, id.get());
            if (r != null) {
                CrashReport.share(a, r);
            }
        });
        TextView report = Ui.link(a, a.getString(R.string.logs_report_button), Ui.LINK, v -> {
            CrashReport.Record r = CrashReport.find(a, id.get());
            if (r != null) {
                CrashReport.openIssue(a, r);
            }
        });
        share.setPadding(0, Ui.dp(a, 9), Ui.dp(a, 18), Ui.dp(a, 9));
        row.addView(share);
        row.addView(report);
        row.setVisibility(View.GONE);
        to.addView(row);
        return row;
    }

    static String gb(long b) {
        return b >= 1e9 ? String.format(Locale.ROOT, "%.2f GB", b / 1e9)
                : b >= 1e6 ? String.format(Locale.ROOT, "%.0f MB", b / 1e6)
                : String.format(Locale.ROOT, "%.0f KB", b / 1e3);
    }

    static String minutes(double s) {
        if (s < 60) {
            return Texts.get(R.string.setup_format_less_than_a_minute);
        }
        long m = Math.round(s / 60);
        return m < 60 ? Texts.get(R.string.setup_time_minutes, m) : Texts.get(R.string.setup_time_hours_minutes, m / 60, m % 60);
    }
}
