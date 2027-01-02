package com.asoft.ios;

/**
 * What a guest card (HostedGuestPanel: iOS 16 and watchOS) tells HostedHomeState beyond the set's own facts: the update's card line
 * and paragraph, the sentence about how the guest draws, and the first-start note. Pure, so a PC JVM test runs the path the panel runs.
 */
final class HostedGuestFacts {
    private HostedGuestFacts() {
    }

    /** A string of the app's resources (the panel gives Activity.getString). */
    interface Words {
        String get(int id, Object... args);
    }

    /** What iOS 7 is and what it does not do: in its Details, set up or not. */
    static String ios7() {
        return Texts.get(R.string.hosted_guest_ios7_summary);
    }

    /**
     * Fills @f's updateLine, updateText, extra and cardNote.
     * @us the set against this build's pins (null: this system has no kernel update to offer, or it was not checked yet)
     * @metalChosen the user's graphics choice is the phone's GPU
     * @metalUsed the next start will draw on the phone's GPU (the choice, a usable GPU and the add-on and the kernel it needs)
     * @cacheMade a Metal start has already reached its first picture (HostedPrefs.metalCacheMade)
     * @extra the sentence about how it draws, before the first-start note
     */
    static void fill(HostedHomeState.Facts f, HostedSystem sys, boolean setWhole, PhoneSetupHosted.UpdateState us, boolean metalChosen,
            boolean metalUsed, boolean cacheMade, String extra, Words w) {
        boolean kernelWaits = us != null && us.needed();
        if (setWhole && kernelWaits && !us.waived) {
            // (the card keeps the first sentence: it says that the kernel is what waits, and where the update is)
            // (after a try that did not finish the card says so: its words and the way past it are in Details)
            f.updateLine = us.unfinished != null ? HostedUpdate.LAST_TRY_LINE
                    : us.action.seed || !sys.metalChoice() ? HostedUpdate.cardLine(us.action, us.plan, us.fetches, us.inputBytes)
                    : w.get(metalChosen ? R.string.guest_card_update_kernel_metal : R.string.guest_card_update_kernel);
            f.updateText = HostedUpdate.panelText(us.action, us.plan,
                    us.unfinished == null ? null : HostedHomeState.firstLines(us.unfinished, 2), us.fetches, us.inputBytes);
        }
        f.extra = extra == null ? "" : extra;
        if (sys.ios7()) {
            f.extra = ios7() + (f.extra.isEmpty() ? "" : " " + f.extra);
            String note = setWhole && us != null ? Ios7Update.note(us.action) : null;
            f.extra += note == null ? "" : " " + note;
        }
        int firstStart = HostedFirstStart.text(sys, metalUsed, cacheMade);
        if (firstStart != 0) {
            String note = w.get(firstStart);
            f.extra = f.extra + (f.extra.isEmpty() ? "" : " ") + note;
            // on the card itself while nothing else waits (an update line has the card's place until it is done)
            f.cardNote = note;
        }
    }
}
