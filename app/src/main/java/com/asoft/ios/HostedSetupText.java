package com.asoft.ios;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The words of the hosted setup (iOS 27's image set, PhoneSetupHosted) that more than one screen says: the Set up
 * row, the home panel, the finished banner and the notification. Plain functions, so a JVM test pins them
 * (HostedSetupTextTest); no Android in here.
 *
 * The one rule they keep: iOS 27 can be started only when the set is complete, which HostedImage.check says (its
 * manifest is there and every file in it). With all eight setup steps done that is so (the last step writes the manifest
 * and checks the set); when a file has gone since, the words say that the set is not whole and what the check found, and
 * never anything that starts.
 */
final class HostedSetupText {
    private HostedSetupText() {}

    /** The small label beside iOS 27's name on the home screen and in Set up: its code runs on the phone's CPU untranslated (no QEMU). */
    static final String NATIVE_TAG = "Native";

    /** The panel's line under the name: what "native" means here, and that it is experimental. */
    static final String PANEL_SUBTITLE = "Runs on the phone's own CPU and GPU, no root. Experimental.";

    /** The Set up section's name. */
    static String sectionName() {
        return Texts.get(R.string.hosted_setup_section_name, HostedSystem.IOS27.name);
    }

    /** The steps are done and the set is not complete (HostedImage.check fails): the part that does not change with what is wrong. */
    static String partial() {
        return Texts.get(R.string.hosted_setup_partial_status);
    }

    /** partial(), then what the image check found (@problem, HostedImage.Check.problem). */
    static String notWhole(String problem) {
        return problem == null || problem.isEmpty() ? partial()
                : Texts.get(R.string.hosted_panel_setting_up_progress_status, partial(), problem);
    }

    /** What the screens call a member of the IPSW, by its role in the plan (HostedSetupPlan.Member.role). */
    private static final Map<String, String> NAMES = new LinkedHashMap<>();

    static {
        NAMES.put("os", "OS image (iOS itself)");
        NAMES.put("systemos", "SystemOS image (system libraries)");
        NAMES.put("app", "AppOS image (built-in apps)");
        NAMES.put("trust-static", "Trust cache (OS)");
        NAMES.put("trust-system", "Trust cache (SystemOS)");
        NAMES.put("trust-app", "Trust cache (AppOS)");
        NAMES.put("roothash-os", "Root hash (OS)");
        NAMES.put("roothash-system", "Root hash (SystemOS)");
        NAMES.put("roothash-app", "Root hash (AppOS)");
        NAMES.put("kernelcache", "Kernelcache");
        NAMES.put("devicetree", "Device tree");
        NAMES.put("buildmanifest", "Build manifest");
        NAMES.put("restore", "Restore list");
    }

    /** The friendly name of the member with @role; @fallback (the member's file name) for a role this table lacks, so a new member of the plan still shows. */
    static String memberName(String role, String fallback) {
        return NAMES.getOrDefault(role, fallback);
    }

    /** The same in @system's words: macOS's OS image is "macOS itself". */
    static String memberName(HostedSystem system, String role, String fallback) {
        if (system.ios7() && HostedIos7.ROOT_ROLE.equals(role)) {
            return "Disk image (" + system.name + " itself)";
        }
        if (system.duo() && "os".equals(role)) {
            return memberName(role, fallback);      // (it is iOS that the image holds)
        }
        if (!system.ios27() && "os".equals(role)) {
            return "OS image (" + system.name + " itself)";
        }
        return memberName(role, fallback);
    }

    /** The finished run's banner on the setup page: @setOk is HostedImage.check(...).ok at that moment. */
    static String banner(boolean setOk) {
        return banner(HostedSystem.IOS27, setOk);
    }

    static String banner(HostedSystem system, boolean setOk) {
        return setOk ? Texts.get(R.string.hosted_setup_banner_done, system.name)
                : Texts.get(R.string.hosted_setup_partial_sentence);
    }

    /** The notification the finished run leaves. */
    static String notification(boolean setOk) {
        return notification(HostedSystem.IOS27, setOk);
    }

    static String notification(HostedSystem system, boolean setOk) {
        return setOk ? Texts.get(R.string.hosted_setup_notification_done, system.name, Brand.NAME) : partial();
    }

    /**
     * The home panel's detail line when the set is not complete and no hosted setup runs. @filesIn: every setup step is
     * done (PhoneSetupHosted.installed), so something was taken from the set since; else @problem is what HostedImage.check
     * found, and @path where the set goes.
     */
    static String panelDetail(boolean filesIn, String problem, String path) {
        return panelDetail(HostedSystem.IOS27, filesIn, problem, path);
    }

    static String panelDetail(HostedSystem system, boolean filesIn, String problem, String path) {
        return panelDetail(system, filesIn, problem != null && problem.startsWith(NOTHING), problem, path);
    }

    static String panelDetail(HostedSystem system, boolean filesIn, boolean missing, String problem, String path) {
        if (filesIn) {
            return notWhole(problem);
        }
        if (missing) {
            // nothing there at all: the way in, with no file path on the home screen
            int gb = system.ios27() ? 11 : system.duo() || system.vision() ? 13 : 14;
            return Texts.get(R.string.hosted_setup_panel_detail_missing, system.name, gb);
        }
        return Texts.get(R.string.hosted_setup_panel_detail_incomplete, problem, path);
    }

    /** What HostedImage.check says when the image folder is not there (the start of its text). */
    static final String NOTHING = "No image set";

    /**
     * Whether @error is the setup stopping for want of a kernel: no kernel was brought and none could be made yet, or the kernel kit is
     * not published. The screens show those words as information (they say what to do), not as a red error.
     */
    static boolean kernelAsk(String error) {
        if (error == null) {
            return false;
        }
        for (HostedSystem s : HostedSystem.ALL) {
            if (error.contains(HostedKit.kernelNotPublished(s))) {
                return true;
            }
        }
        return error.contains(HostedKernelImport.NEEDED);
    }

    /**
     * The Set up line while the kernel step is next and nothing has been chosen: with a kernel kit in the plan, that the phone makes the
     * kernel itself (what from, how big, where to put the file instead of the download) and that a PC-built one can be chosen instead;
     * without one, what HostedKernelImport.neededText says. @plan may be null (a build that cannot read its plan).
     */
    static String kernelNext(java.io.File importDir, HostedSetupPlan plan) {
        if (plan == null || plan.kernelKit == null) {
            return HostedKernelImport.neededText(importDir);
        }
        String url = plan.kernelKit.kit.url;
        return "Next the setup makes " + plan.system.name + "'s kernel on this phone, from Apple's kernelcache and a helper file (" + url.substring(url.lastIndexOf('/') + 1)
                + ", about " + Math.round(plan.kernelKit.kit.size / 1e6) + " MB: downloaded, or taken from " + importDir.getPath()
                + " when it is there). Tap Resume. To use a kernel.kc built on a PC instead, choose it below.";
    }
}
