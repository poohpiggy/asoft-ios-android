package com.asoft.ios;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;

import java.util.List;

/**
 * The Duo's own rows in its Details: how it is folded, which screen when it is not, the crease and the cracked screen (those two at
 * once), the sharper picture and the frame rate (the others for the next start or opening).
 */
final class DuoRows {
    private DuoRows() {}

    static void add(Activity a, List<HomeSystem.Row> rows, Runnable changed) {
        DuoMode m = DuoMode.of(a);
        rows.add(HomeSystem.Row.of(a.getString(R.string.duo_fold_label), m.label(), () -> askWay(a, changed)));
        if (m.way == DuoMode.Way.ONE) {
            rows.add(HomeSystem.Row.of(a.getString(R.string.duo_screen_label), m.screen.label, () -> askScreen(a, changed)));
        }
        boolean crease = DuoMode.crease(a), cracks = DuoMode.cracks(a), drawn = m.drawn();
        rows.add(HomeSystem.Row.of(DuoMenu.CREASE, a.getString(crease ? R.string.settings_toggle_on : R.string.settings_toggle_off), () -> {
            DuoMode.keepCrease(a, !DuoMode.crease(a));
            changed.run();
        }));
        rows.add(HomeSystem.Row.of(DuoMenu.CRACK,
                a.getString(!drawn ? R.string.duo_fold_bar_only_status : cracks ? R.string.settings_toggle_on : R.string.settings_toggle_off), () -> {
                    if (!drawn) {
                        Toast.makeText(a, DuoMenu.REAL, Toast.LENGTH_LONG).show();
                        return;
                    }
                    new Ask(a)
                            .setTitle(DuoMenu.CRACK)
                            .setMessage(DuoMenu.PRICE)
                            .setPositiveButton(cracks ? R.string.common_turn_off : R.string.common_turn_on, (d, w) -> {
                                DuoMode.keepCracks(a, !cracks);
                                changed.run();
                            })
                            .setNegativeButton(R.string.common_cancel, null)
                            .show();
                }));
        boolean sharp = !HostedPrefs.renderFast(a, HostedSystem.DUO);
        rows.add(HomeSystem.Row.of(a.getString(R.string.hosted_display_sharper_title),
                a.getString(sharp ? R.string.settings_toggle_on : R.string.settings_toggle_off), () -> new Ask(a)
                        .setTitle(R.string.hosted_display_sharper_title)
                        .setMessage(R.string.duo_sharper_message)
                        .setPositiveButton(sharp ? R.string.common_turn_off : R.string.common_turn_on, (d, w) -> {
                            HostedPrefs.setRenderFast(a, HostedSystem.DUO, sharp);
                            next(a);
                            changed.run();
                        })
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()));
        boolean hz60 = HostedPrefs.hz60(a, HostedSystem.DUO);
        rows.add(HomeSystem.Row.of(HostedPrefs.frameRateTitle(),
                a.getString(hz60 ? R.string.duo_frame_rate_60_label : R.string.duo_frame_rate_panel_label), () -> new Ask(a)
                        .setTitle(HostedPrefs.frameRateTitle())
                        .setMessage(HostedPrefs.frameRateExplain(HostedSystem.DUO))
                        .setPositiveButton(hz60 ? R.string.duo_frame_rate_use_panel_button : R.string.duo_frame_rate_use_60_button, (d, w) -> {
                            HostedPrefs.setHz60(a, HostedSystem.DUO, !hz60);
                            next(a);
                            changed.run();
                        })
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()));
    }

    /** The long press on the fold bar: the two screen settings, and the repair while the screen is broken. */
    static void menu(Activity a, boolean broken, Runnable repair) {
        List<DuoMenu.Item> items = DuoMenu.items(broken);
        boolean crease = DuoMode.crease(a), cracks = DuoMode.cracks(a);
        String[] labels = new String[items.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = DuoMenu.label(items.get(i), crease, cracks);
        }
        new Ask(a).setTitle(R.string.duo_screen_label).setMessage(DuoMenu.PRICE).setItems(labels, (d, which) -> {
            d.dismiss();
            switch (items.get(which)) {
                case CREASE:
                    DuoMode.keepCrease(a, !crease);
                    break;
                case CRACK:
                    DuoMode.keepCracks(a, !cracks);
                    break;
                default:
                    repair.run();
                    break;
            }
        }).show();
    }

    /** The long press on the repair chip: no more breaking. */
    static void never(Activity a) {
        new Ask(a).setTitle(DuoMenu.CRACK).setItems(new String[] {DuoMenu.NEVER}, (d, which) -> {
            d.dismiss();
            DuoMode.keepCracks(a, false);
        }).show();
    }

    private static void askWay(Activity a, Runnable changed) {
        final DuoMode.Way[] ways = DuoMode.phoneFolds(a) ? new DuoMode.Way[] {DuoMode.Way.HINGE, DuoMode.Way.BAR, DuoMode.Way.ONE}
                : new DuoMode.Way[] {DuoMode.Way.BAR, DuoMode.Way.ONE};
        String[] labels = new String[ways.length];
        int now = 0;
        for (int i = 0; i < ways.length; i++) {
            labels[i] = DuoMode.label(ways[i]);
            now = ways[i] == DuoMode.of(a).way ? i : now;
        }
        new AlertDialog.Builder(a).setTitle(R.string.duo_fold_label).setSingleChoiceItems(labels, now, (d, which) -> {
            d.dismiss();
            DuoMode.keep(a, ways[which]);
            changed.run();
            if (ways[which] == DuoMode.Way.ONE) {
                askScreen(a, changed);
            }
        }).setNegativeButton(R.string.common_cancel, null).show();
    }

    private static void askScreen(Activity a, Runnable changed) {
        final DuoMode.Screen[] all = DuoMode.Screen.values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }
        new AlertDialog.Builder(a).setTitle(R.string.duo_screen_label).setSingleChoiceItems(labels, DuoMode.of(a).screen.ordinal(), (d, which) -> {
            d.dismiss();
            DuoMode.keep(a, all[which]);
            changed.run();
        }).setNegativeButton(R.string.common_cancel, null).show();
    }

    private static void next(Activity a) {
        if (HostedService.running(HostedSystem.DUO)) {
            Toast.makeText(a, R.string.duo_next_start_toast, Toast.LENGTH_SHORT).show();
        }
    }
}
