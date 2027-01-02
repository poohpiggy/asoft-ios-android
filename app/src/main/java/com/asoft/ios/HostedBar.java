package com.asoft.ios;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;

/**
 * The side bar of iOS 27's screen, the same one the other screens have (ScreenActivity): a handle that opens it and moves it
 * up and down the right edge (where it sits and whether it is open are the same two preferences, "bar-y" and "bar-open" of
 * "guest", so it stays where the user left it), and under the handle Home, the side button, the touch lock, Android's
 * screen pinning and Turn off. Each button says what it does on a long press. There is no Saves: iOS 27 here has no
 * saved states, it keeps its Data store; Turn off stands in its place, with its own icon (the power icon is the side
 * button's, as on the other screens).
 *
 * <p>Closed, the bar is a thin line on the edge ({@link #slim}; the round handle of before is the other choice): a tap or a
 * pull away from the edge opens it, a drag along the edge moves it. The line is 5 dp wide in a strip of 24 dp that takes the
 * touches, and that strip is kept out of Android's back swipe. Open, the bar says the app's name over its handle.
 *
 * <p>visionOS has one button more, the head's (only on a phone with a rotation sensor): a tap recentres, a long press turns head
 * tracking off or on (its icon is dim while off). And the goggles' (HostedGoggles): a tap puts the picture into phone goggles, a
 * long press fits the lenses. With them, the keyboard's and a controller's there are more buttons than a phone held across is
 * high (the last one is Turn off): the buttons then stand in two columns (BarButtons, {@link #fit}).
 */
final class HostedBar {
    /** What the buttons do; the activity knows the screen and the guest. */
    interface Actions {
        /** iOS's Home: wakes a display that is off, else the swipe up from the bottom edge. */
        void home();

        /** iOS's side button, one short press: locks iOS (its display goes off), or wakes a display that is off. */
        void sideButton();

        /** Touches on the picture go to iOS (false) or nowhere (true). */
        void touchLock(boolean locked);

        /** Shows or hides the on-screen keyboard (there is a button for it only where the guest takes one: macOS). */
        void keyboard();

        /** visionOS: the way the phone is held now becomes straight ahead. */
        default void recentre() {
        }

        /** visionOS: the head follows the phone, or looks straight ahead. */
        default void headTracking(boolean on) {
        }

        /** visionOS: the picture for phone goggles. */
        default void goggles() {
        }

        /** visionOS: the controller's sensitivity page. */
        default void sensitivity() {
        }
    }

    private static final String PREFS = "guest";

    private final Activity activity;
    private final Actions actions;
    private final LinearLayout bar;
    private final BarButtons items;
    private final ImageButton handle, touchLockButton, pinButton;
    /** The closed bar's thin line: the strip that takes its touches, and the line drawn in it. */
    private final FrameLayout tab;
    private final View line;
    private final TextView brand;
    private final GradientDrawable ground;
    private float downX;
    private boolean pulled;
    /** Where the line was when it opened the bar (-1: not known, or the open bar was moved): closing puts it back there. */
    private int lineTop = -1;
    private boolean touchLocked;
    /** visionOS's head button; null where there is none. */
    private ImageButton headButton;
    /** visionOS's sensitivity button, shown while a controller is there; null elsewhere. */
    private ImageButton slidersButton;
    /** The running system's name (iOS 27 or macOS) for the buttons' words. */
    private final String name;
    private float downY;
    private int from;
    private long downAt;
    private boolean moved;

    /** iOS 27's words keep their existing resources; another system's are formatted with its own name. */
    private String word(int ios27, int other) {
        return HostedService.system().ios27() ? activity.getString(ios27) : activity.getString(other, name);
    }

    /** The bar's height with @buttons buttons, the handle among them: 44 dp each and 3 dp of padding at both ends. */
    static int heightDp(int buttons) {
        return 44 * buttons + 6;
    }

    HostedBar(Activity a, Actions actions, boolean withKeyboard, boolean withHead) {
        this.activity = a;
        this.actions = actions;
        this.name = HostedService.system().name;
        bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        bar.setPadding(dp(3), dp(3), dp(3), dp(3));
        ground = new GradientDrawable();
        ground.setColor(0xaa000000);
        ground.setCornerRadius(dp(26));
        boolean left = onLeft();
        tab = new FrameLayout(a);
        line = new View(a);
        FrameLayout.LayoutParams ll = new FrameLayout.LayoutParams(dp(LINE_DP), dp(LINE_LONG_DP),
                Gravity.CENTER_VERTICAL | (left ? Gravity.START : Gravity.END));
        ll.setMarginStart(left ? dp(2) : 0);
        ll.setMarginEnd(left ? 0 : dp(2));
        tab.addView(line, ll);
        tab.setLayoutParams(new LinearLayout.LayoutParams(dp(STRIP_DP), dp(LINE_LONG_DP + 16)));
        tab.setContentDescription(a.getString(R.string.hosted_bar_tab_desc, Brand.NAME));
        tab.setOnTouchListener(this::onHandleTouch);
        // Android's back swipe starts on this edge too: the strip is the bar's (far under the 200 dp an app may keep)
        tab.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                v.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t))));
        bar.addView(tab);
        brand = new TextView(a);
        brand.setText(Brand.NAME);
        brand.setTextSize(8);
        brand.setTextColor(0xccffffff);
        brand.setMaxLines(1);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(0, dp(5), 0, 0);
        bar.addView(brand, new LinearLayout.LayoutParams(-2, -2));
        handle = button(R.drawable.ic_bar_handle, null, null);
        handle.setOnTouchListener(this::onHandleTouch);
        bar.addView(handle);
        items = new BarButtons(a);
        items.addView(button(R.drawable.ic_bar_home, activity.getString(R.string.hosted_bar_home_desc), actions::home));
        items.addView(button(R.drawable.ic_bar_power, word(R.string.hosted_bar_side_desc, R.string.hosted_bar_side_system_desc), actions::sideButton));
        if (withHead) {
            headButton = button(R.drawable.ic_bar_head, activity.getString(R.string.hosted_bar_head_desc),
                    this::tapHead);
            headButton.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                toggleHead();
                return true;
            });
            showHead(HostedPrefs.headTracking(a));
            items.addView(headButton);
        }
        if (HostedService.system().vision()) {
            ImageButton goggles = button(R.drawable.ic_bar_goggles, activity.getString(R.string.hosted_bar_goggles_desc),
                    actions::goggles);
            goggles.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                HostedGoggles.adjust(a);
                return true;
            });
            items.addView(goggles);
            slidersButton = button(R.drawable.ic_bar_sliders, activity.getString(R.string.hosted_bar_sensitivity_desc), actions::sensitivity);
            slidersButton.setVisibility(View.GONE);
            items.addView(slidersButton);
        }
        touchLockButton = button(R.drawable.ic_bar_touch, word(R.string.hosted_bar_touch_desc, R.string.hosted_bar_touch_system_desc),
                this::toggleTouchLock);
        items.addView(touchLockButton);
        if (withKeyboard) {
            items.addView(button(R.drawable.ic_bar_keyboard, activity.getString(R.string.hosted_bar_keyboard_desc), actions::keyboard));
        }
        pinButton = button(R.drawable.ic_bar_pin, word(R.string.hosted_bar_pin_desc, R.string.hosted_bar_pin_system_desc),
                this::togglePin);
        items.addView(pinButton);
        items.addView(button(R.drawable.ic_bar_off, word(R.string.hosted_bar_off_desc, R.string.hosted_bar_off_system_desc), this::askTurnOff));
        // its own width: the default (as wide as the bar) would cut the second column
        bar.addView(items, new LinearLayout.LayoutParams(-2, -2));
        show(prefs().getBoolean("bar-open", false));
    }

    /** The line's width and length, and the width of the strip that takes its touches, in dp. */
    static final int LINE_DP = 5, LINE_LONG_DP = 56, STRIP_DP = 24;

    /** The closed bar is the thin line (true, the default) or the round handle of before. */
    static boolean slim(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("bar-slim", true);
    }

    static void setSlim(Context c, boolean slim) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("bar-slim", slim).apply();
    }

    static String slimLabel(boolean slim) {
        return Texts.get(slim ? R.string.hosted_bar_slim_thin_label : R.string.hosted_bar_slim_round_label);
    }

    /** The settings' row. */
    static String slimMenu(boolean slim) {
        return Texts.get(R.string.hosted_bar_slim_title, slimLabel(slim)) + "\u2026";
    }

    /** The settings' question; @changed runs after a choice. */
    static void askSlim(Activity a, Runnable changed) {
        boolean on = slim(a);
        new Ask(a)
                .setTitle(a.getString(R.string.hosted_bar_slim_title, slimLabel(on)))
                .setMessage(R.string.hosted_bar_slim_message)
                .setPositiveButton(on ? R.string.hosted_bar_slim_use_round_button : R.string.hosted_bar_slim_use_thin_button, (d, w) -> {
                    setSlim(a, !on);
                    Toast.makeText(a, a.getString(R.string.hosted_bar_slim_title, slimLabel(!on)), Toast.LENGTH_SHORT).show();
                    if (changed != null) {
                        changed.run();
                    }
                })
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }

    /** The bar as a row (the Duo held upright): it stands under the picture, at @rowTop, and is not moved. */
    private boolean across;
    private int rowTop;

    /** A row with its top at @top, or (false) the column at the edge. The Duo's (DuoCase). */
    void across(boolean row, int top) {
        if (across == row && rowTop == top) {
            return;
        }
        across = row;
        rowTop = top;
        int way = row ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL;
        bar.setOrientation(way);
        bar.setGravity(row ? Gravity.CENTER_VERTICAL : Gravity.CENTER_HORIZONTAL);
        items.setRow(row);
        brand.setPadding(row ? dp(10) : 0, row ? 0 : dp(5), 0, 0);
        tab.setLayoutParams(new LinearLayout.LayoutParams(dp(row ? LINE_LONG_DP + 16 : STRIP_DP), dp(row ? STRIP_DP : LINE_LONG_DP + 16)));
        FrameLayout.LayoutParams ll = new FrameLayout.LayoutParams(dp(row ? LINE_LONG_DP : LINE_DP), dp(row ? LINE_DP : LINE_LONG_DP),
                row ? Gravity.CENTER : Gravity.CENTER_VERTICAL | Gravity.END);
        ll.setMarginEnd(row ? 0 : dp(2));
        line.setLayoutParams(ll);
        bar.post(this::place);
    }

    /** The key of the bar's place: the Duo's bar has a strip of its own, so its place is its own too. */
    private static String placeKey() {
        return HostedService.system().duo() ? "bar-y-duo" : "bar-y";
    }

    /** Opens or closes the bar: which of the line, the handle, the name and the buttons there are, and its ground. */
    private void show(boolean open) {
        boolean thin = !open && slim(activity);
        items.setVisibility(open ? View.VISIBLE : View.GONE);
        brand.setVisibility(open ? View.VISIBLE : View.GONE);
        handle.setVisibility(thin ? View.GONE : View.VISIBLE);
        tab.setVisibility(thin ? View.VISIBLE : View.GONE);
        bar.setBackground(thin ? null : ground);
        int pad = thin ? 0 : dp(3);
        bar.setPadding(pad, pad, pad, pad);
        showToggles();
    }

    /** True where a pull of @dx (to the right positive) by more than @slop goes away from the bar's edge, more across than along. */
    static boolean pullsOpen(float dx, float dy, int slop, boolean barOnLeft) {
        float in = barOnLeft ? dx : -dx;
        return in > slop && in > Math.abs(dy);
    }

    /** The systems whose bar is at the left edge ({@link #layoutParams} says why). */
    private static boolean onLeft() {
        return HostedService.system().watch() || HostedService.system().vision();
    }

    /**
     * Mid right edge: iOS keeps nothing there on the lock screen, home screen or dock. The watch's right edge is its crown's and
     * side button's (HostedWatchCase), so its bar is on the left. visionOS's Digital Crown is at the right edge (HostedVisionCrown): its bar is on the left too.
     */
    FrameLayout.LayoutParams layoutParams() {
        return new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | (onLeft() ? Gravity.START : Gravity.END));
    }

    View view() {
        return bar;
    }

    private SharedPreferences prefs() {
        return activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE);
    }

    private int dp(float v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }

    private void toast(String s) {
        Toast.makeText(activity, s, Toast.LENGTH_LONG).show();
    }

    /** A round icon button of the bar; @label is its long press's tooltip. */
    private ImageButton button(int icon, String label, Runnable r) {
        ImageButton b = new ImageButton(activity);
        b.setImageResource(icon);
        b.setScaleType(ImageView.ScaleType.CENTER);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        b.setBackground(round(false));
        // never focused: Enter from a physical keyboard would click it (Home!)
        b.setFocusable(false);
        if (label != null) {
            b.setContentDescription(label);
            b.setTooltipText(label);
            // a finger's long press: One UI shows no tooltip for it, so say it here
            b.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                toast(label);
                return true;
            });
        }
        if (r != null) {
            b.setOnClickListener(v -> r.run());
        }
        return b;
    }

    /** A bar button's background: a round ripple, filled red while its lock is on. */
    private static android.graphics.drawable.Drawable round(boolean on) {
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(Color.WHITE);
        GradientDrawable fill = null;
        if (on) {
            fill = new GradientDrawable();
            fill.setShape(GradientDrawable.OVAL);
            fill.setColor(0xffc62828);
        }
        return new RippleDrawable(ColorStateList.valueOf(0x40ffffff), fill, mask);
    }

    /** The handle: a tap opens or closes the bar, a drag moves it, a long press says so. */
    private boolean onHandleTouch(View v, MotionEvent e) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bar.getLayoutParams();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downY = e.getRawY();
                downX = e.getRawX();
                pulled = false;
                from = lp.topMargin;
                downAt = android.os.SystemClock.uptimeMillis();
                moved = false;
                v.setPressed(true);
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dy = e.getRawY() - downY;
                if (pulled) {
                    return true;
                }
                // the thin line: a pull away from the edge opens the bar
                if (across) {
                    if (v == tab && Math.hypot(e.getRawX() - downX, dy) > 2 * ViewConfiguration.get(activity).getScaledTouchSlop()) {
                        pulled = true;
                        v.setPressed(false);
                        open(true);
                    }
                    return true;
                }
                if (!moved && v == tab && pullsOpen(e.getRawX() - downX, dy, ViewConfiguration.get(activity).getScaledTouchSlop(),
                        onLeft())) {
                    pulled = true;
                    v.setPressed(false);
                    v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    open(true);
                    return true;
                }
                if (!moved && Math.abs(dy) > ViewConfiguration.get(activity).getScaledTouchSlop()) {
                    moved = true;
                    v.setPressed(false);
                }
                if (moved) {
                    int h = ((View) bar.getParent()).getHeight();
                    lp.topMargin = top(from + Math.round(dy), h, wholeHeight());
                    bar.setLayoutParams(lp);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                v.setPressed(false);
                if (pulled) {
                    return true;
                }
                if (moved) {
                    lineTop = -1;
                    int h = ((View) bar.getParent()).getHeight();
                    if (h > 0) {
                        prefs().edit().putFloat(placeKey(), (float) lp.topMargin / h).apply();
                    }
                } else if (android.os.SystemClock.uptimeMillis() - downAt >= ViewConfiguration.getLongPressTimeout()) {
                    toast(activity.getString(R.string.hosted_bar_handle_toast));
                } else {
                    toggle();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                v.setPressed(false);
                return true;
            default:
                return false;
        }
    }

    /** As many columns of buttons as the screen's height asks for (as a row: rows, for its width). */
    private void fit() {
        View parent = (View) bar.getParent();
        int room = parent == null ? 0 : across ? parent.getWidth() : parent.getHeight();
        if (room <= 0 || items.getVisibility() != View.VISIBLE) {
            return;
        }
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        brand.measure(free, free);
        handle.measure(View.MeasureSpec.makeMeasureSpec(dp(44), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(dp(44), View.MeasureSpec.EXACTLY));
        int rest = across ? brand.getMeasuredWidth() + handle.getMeasuredWidth() + bar.getPaddingLeft() + bar.getPaddingRight()
                : brand.getMeasuredHeight() + handle.getMeasuredHeight() + bar.getPaddingTop() + bar.getPaddingBottom();
        items.setLines(BarButtons.lines(items.shown(), room - rest, dp(44)));
    }

    /** The bar's height when nothing cuts it: near the bottom the parent lays out only what fits under its top margin. */
    private int wholeHeight() {
        fit();
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        bar.measure(free, free);
        return bar.getMeasuredHeight();
    }

    private void open(boolean open) {
        if (across) {
            show(open);
            prefs().edit().putBoolean("bar-open", open).apply();
            place();
            return;
        }
        int before = wholeHeight();
        show(open);
        prefs().edit().putBoolean("bar-open", open).apply();
        View parent = (View) bar.getParent();
        int h = parent == null ? 0 : parent.getHeight(), now = wholeHeight();
        if (h <= 0 || now <= 0) {
            bar.post(this::place);
            return;
        }
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bar.getLayoutParams();
        // the open bar is taller than the line: it stays around the same middle (the round handle stays under the finger),
        // and whole on the screen
        int want = lp.topMargin + (slim(activity) ? (before - now) / 2 : 0);
        if (slim(activity) && open) {
            lineTop = lp.topMargin;
        } else if (slim(activity) && lineTop >= 0) {
            want = lineTop;
            lineTop = -1;
        }
        lp.topMargin = top(want, h, now);
        bar.setLayoutParams(lp);
        prefs().edit().putFloat(placeKey(), (float) lp.topMargin / h).apply();
    }

    /** Opens the closed bar, closes the open one (the handle's tap, or a controller's button). */
    void toggle() {
        open(items.getVisibility() != View.VISIBLE);
    }

    /** A controller is there, or none. */
    void controller(boolean there) {
        if (slidersButton != null && (slidersButton.getVisibility() == View.VISIBLE) != there) {
            slidersButton.setVisibility(there ? View.VISIBLE : View.GONE);
            bar.post(this::place);
        }
    }

    /** The settings changed the closed bar's look while this screen stood. */
    void refresh() {
        show(items.getVisibility() == View.VISIBLE);
        bar.post(this::place);
    }

    /** The bar's top margin for a wanted @top: whole on a parent of height @h. */
    static int top(int top, int h, int barHeight) {
        return Math.max(0, Math.min(h - barHeight, top));
    }

    /** Where the bar sits for the saved share @y of the height (the middle when there is none), whole on the screen. */
    static int topFor(float y, int h, int barHeight) {
        return top(y < 0 ? (h - barHeight) / 2 : Math.round(y * h), h, barHeight);
    }

    /** Puts the bar where it was left (a share of the height; the middle at first), whole on the screen. */
    void place() {
        View parent = (View) bar.getParent();
        if (parent == null) {
            return;
        }
        int h = parent.getHeight(), bh = wholeHeight();
        if (h == 0 || bh == 0) {
            bar.post(this::place);
            return;
        }
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bar.getLayoutParams();
        int want = across ? top(rowTop + Math.max(0, (dp(DuoGeometry.BAR_DP) - bh) / 2), h, bh) : topFor(prefs().getFloat(placeKey(), -1f), h, bh);
        int gravity = across ? Gravity.TOP | Gravity.CENTER_HORIZONTAL : layoutParams().gravity;
        if (lp.topMargin != want || lp.gravity != gravity) {
            lp.topMargin = want;
            lp.gravity = gravity;
            bar.setLayoutParams(lp);
        }
    }

    private void tapHead() {
        if (HostedPrefs.headTracking(activity)) {
            headButton.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            actions.recentre();
        } else {
            toast(activity.getString(R.string.hosted_bar_head_off_hint_toast));
        }
    }

    private void toggleHead() {
        boolean on = !HostedPrefs.headTracking(activity);
        HostedPrefs.setHeadTracking(activity, on);
        showHead(on);
        actions.headTracking(on);
        toast(activity.getString(on ? R.string.hosted_bar_head_on_toast : R.string.hosted_bar_head_off_toast));
    }

    private void showHead(boolean on) {
        headButton.setImageAlpha(on ? 255 : 90);
    }

    private void toggleTouchLock() {
        touchLocked = !touchLocked;
        actions.touchLock(touchLocked);
        touchLockButton.setImageResource(touchLocked ? R.drawable.ic_bar_touch_off : R.drawable.ic_bar_touch);
        showToggles();
        toast(touchLocked ? word(R.string.hosted_bar_touch_on_toast, R.string.hosted_bar_touch_on_system_toast)
                : activity.getString(R.string.hosted_bar_touch_off_toast));
    }

    boolean pinned() {
        return activity.getSystemService(ActivityManager.class).getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE;
    }

    /**
     * The pin: Android's screen pinning (lock task), the only way an app keeps the phone's edge swipes (the notification
     * shade from the top, home from the bottom) from taking touches meant for iOS. Android asks the user once; the pin comes
     * off here again, or with Android's own unpin gesture.
     */
    private void togglePin() {
        try {
            if (pinned()) {
                activity.stopLockTask();
            } else {
                activity.startLockTask();
            }
        } catch (RuntimeException e) {
            toast(activity.getString(R.string.hosted_bar_pin_failed_toast, e.getMessage()));
        }
        // the state changes after Android's question: shown when the window gets its focus back, and here
        pinButton.postDelayed(this::showToggles, 1_500);
    }

    /** iOS 27 ends the way a TERM ends it (its tasks end, the Data store is synced): behind a question. */
    private void askTurnOff() {
        closeQuestion();
        offQuestion = new Ask(activity)
                .setTitle(word(R.string.hosted_bar_off_title, R.string.hosted_bar_off_system_title))
                .setMessage(word(R.string.hosted_bar_off_message, R.string.hosted_bar_off_system_message))
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.hosted_bar_off_confirm_button, (d, w) -> HostedService.stop(activity))
                .show();
    }

    private Ask.Shown offQuestion;

    /** The small window has no room for the question (its buttons fell outside it): it is closed, the bar asks again. */
    void closeQuestion() {
        if (offQuestion != null && offQuestion.isShowing()) {
            offQuestion.cancel();
        }
        offQuestion = null;
    }

    /** The touch lock and pin buttons are red while on; the closed bar's handle too, so a lock is never hidden. */
    void showToggles() {
        boolean pin = pinned(), open = items.getVisibility() == View.VISIBLE;
        touchLockButton.setBackground(round(touchLocked));
        pinButton.setBackground(round(pin));
        handle.setBackground(round(!open && (touchLocked || pin)));
        GradientDrawable l = new GradientDrawable();
        l.setCornerRadius(dp(LINE_DP));
        l.setColor(touchLocked || pin ? 0xffc62828 : 0xcc000000);
        l.setStroke(Math.max(1, dp(0.75f)), 0x99ffffff);
        line.setBackground(l);
        bar.setAlpha(open || touchLocked || pin ? 0.9f : tab.getVisibility() == View.VISIBLE ? 0.8f : 0.55f);
    }
}
