package com.asoft.ios;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * What the hosted setup says and needs, per system: the step table with its words, the space a step needs, the notification's titles, the
 * setup page's section and its lines. iOS 27's are what they always were (PhoneSetupHosted.STEPS, its addGB and needBytes, byte for
 * byte); macOS's come from its plan (sizes) and say macOS and the Mac, never iOS, iPhone or SpringBoard. No Android classes:
 * HostedSetupWordsTest runs it on a PC JVM.
 *
 * macOS's space is the sum of the steps still to run, as the whole setup is one stretch of 25 GB or so at the start: the download
 * (the plan's own size), the decrypt (3.6 GB net), the seed job's scratch (5.5 GB), the kits and the kernel (0.8 GB) and 1.5 GB of margin.
 * iOS 27's is the one step that runs next and the margin (its steps free what they use as they go).
 */
final class HostedSetupWords {
    private HostedSetupWords() {}

    /** The margin every need carries, in GB. */
    static final double MARGIN_GB = 1.5;

    /** A build without the system's plan (assets/setup/<id>.json): its words, which are an own answer (no record). */
    static String noSetup(HostedSystem s) {
        return "This build has no " + s.name + " setup yet.";
    }

    /** The marks of the stops that are answers and not errors (OwnAnswer): what to do is in the words, and nothing was changed. */
    static boolean isOwn(String message) {
        return message != null && (message.contains(" setup yet.") && message.startsWith("This build has no ")
                || message.contains("Nothing was changed.") || message.contains("tap Set up and fill it in"));
    }

    // -- the steps ------------------------------------------------------------------------------------------------

    private static String gb(double bytes) {
        return String.format(Locale.ROOT, "%.1f GB", bytes / 1e9);
    }

    /**
     * The steps and what the screen calls them: [id, words]. iOS 27's table is the one PhoneSetupHosted.STEPS holds; macOS's has the
     * same ids with its own words and the plan's sizes (@plan may be null: no sizes then).
     */
    static String[][] steps(HostedSystem s, HostedSetupPlan plan) {
        if (s.ios27()) {
            return PhoneSetupHosted.STEPS;
        }
        String os = plan == null ? s.name : plan.os + " " + plan.version;
        if (s.ios7()) {
            return new String[][] {
                    {"fetch", os + " from Apple" + (plan == null ? "" : ", about " + gb(plan.downloadBytes()))},
                    {"kit", "Our graphics engine and patch list"},
                    {"root", "Open iOS's disk image with your key"},
                    {"image", "Make the image set and the Data seed"},
                    {"kernel", "Make " + s.name + "'s kernel collection"},
                    {"manifest", "Write the manifest and check the whole set"},
            };
        }
        if (s.duo()) {
            // iOS 27's steps, and "device" before the kernel: the files the iPhone Duo has beside iOS 27's (HostedDuoSetup)
            return new String[][] {
                    {"fetch", os + " for the iPhone Duo from Apple" + (plan == null ? "" : ", about " + gb(plan.downloadBytes()))},
                    {"decrypt", "Decrypt the OS and SystemOS images"},
                    {"hashes", "Chunk hashes of the three images"},
                    {"verify", "Check every file against Apple's pins"},
                    {"kit", "OneiOS's helper files, about 37 MB"},
                    {"seed", "Make the iPhone Duo's Data seed"},
                    {HostedDuoSetup.MARK, "Make the iPhone Duo's identity and tables"},
                    {"kernel", "Make the iPhone Duo's kernel collection"},
                    {"manifest", "Write the manifest and check the whole set"},
            };
        }
        // (no "kit" row: these systems' helper kits are not fetched, HostedSetupPlan.Kit.fetched; iOS 27's table above has it)
        return new String[][] {
                {"fetch", os + " from Apple" + (plan == null ? "" : ", about " + gb(plan.downloadBytes()))},
                {"decrypt", s.ios16() ? "Make the OS image (iOS 16's disk image into the raw volume)" : "Decrypt the OS image"},
                {"hashes", "Chunk hashes of the image"},
                {"verify", "Check every file against Apple's pins"},
                {"seed", s.vision() ? "Fetch the rooms from Apple and make the Data seed" : s.own() ? "Make the Data seed and the device file" : "Make the Mac's Data seed"},
                {"kernel", "Make " + s.name + "'s kernel collection"},
                {"manifest", "Write the manifest and check the whole set"},
        };
    }

    // -- space ----------------------------------------------------------------------------------------------------

    /**
     * GB (10^9) @step adds on top of what is there, at most. iOS 27's are PhoneSetupHosted.addGB. macOS's: the plan's download, 3.6 GB for
     * the decrypt, 5.5 GB for the seed job (its scratch disk, the seed and the unpacked answer), 0.1 GB for the helper files, 0.6 GB for
     * the kernel and 0.05 GB for the manifest.
     */
    static double addGB(HostedSystem s, HostedSetupPlan plan, String step) {
        if (s.ios27()) {
            return PhoneSetupHosted.addGB(step);
        }
        if (s.ios7()) {
            return HostedIos7.addGB(step);
        }
        if (s.own() && plan != null) {
            return ownAddGB(s, plan, step);
        }
        if (s.duo() && plan != null) {
            // (the seed job in the native tool had 2.6 GB in its work folder at most, measured on a PC: the copy of /private/var and the seed)
            return "decrypt".equals(step) ? decryptGB(plan) : "seed".equals(step) ? 2.8 : ownAddGB(s, plan, step);
        }
        switch (step) {
            case "fetch": return plan == null ? 13.75 : Math.ceil(plan.downloadBytes() / 1e7) / 100;
            case "decrypt": return 3.6;
            case "seed": return 5.5;
            case "kit": return 0.1;
            case "kernel": return 0.6;
            case "manifest": return 0.05;
            default: return 0.1;
        }
    }

    /**
     * watchOS and iOS 16, from the plan's sizes. The fetch writes each member as it will be on the disk (a deflated one inflated: iOS 16's
     * SystemOS cryptex is 1.1 GB in the zip and 2.7 GB on the disk). The decrypt of the watch writes the 9.0 GB image while the 5.0 GB AEA
     * file is freed behind it (3.9 GB net); iOS 16's UDIF file (4.7 GB) stays until the 5.6 GB raw image is whole, so that step adds the
     * whole image (the peak of the whole setup: fetch + this step). The seed job: its scratch disk (the copy and the seed, sparse, 0.5 to
     * 1 GB), the out disk and the unpacked answer, 1.5 GB at most for either system (the seed is 0.2 and 0.5 GB). The kernel 0.6 GB.
     */
    static double ownAddGB(HostedSystem s, HostedSetupPlan plan, String step) {
        switch (step) {
            case "fetch": {
                long n = 0;
                for (HostedSetupPlan.Member m : plan.members) {
                    n += m.bytes;
                }
                return Math.ceil(n / 1e7) / 100;
            }
            case "decrypt": {
                HostedSetupPlan.Member big = null;
                for (HostedSetupPlan.Member m : plan.members) {
                    if (m.converted() && (big == null || m.bytes > big.bytes)) {
                        big = m;
                    }
                }
                double img = big == null ? 0 : plan.file(big.to).size / 1e9;
                return Math.ceil((big != null && big.aea ? img - big.bytes / 1e9 : img) * 100) / 100;
            }
            // (visionOS: the rooms' pieces and files, a copy of /private/var and a 1 GB seed)
            case "seed": return s.vision() ? 3.0 : 1.5;
            case "kit": return 0.1;
            case "kernel": return 0.6;
            case "manifest": return 0.05;
            default: return 0.1;
        }
    }

    /**
     * GB the decrypt adds: every image less the encrypted file it is made of, which is freed behind the decrypt. The files that still
     * wait are in the fetch's own size, so a need that adds the two up counts them.
     */
    static double decryptGB(HostedSetupPlan plan) {
        long n = 0;
        for (HostedSetupPlan.Member m : plan.members) {
            if (m.aea) {
                n += plan.file(m.to).size - m.bytes;
            }
        }
        return Math.ceil(n / 1e7) / 100;
    }

    /**
     * Bytes that must be free for the step that is next (the first of @s's table that is not @done): iOS 27's the step's own addGB and the
     * margin; macOS's the sum of that step and every step after it, and the margin. 0 when all are done.
     */
    static long needBytes(HostedSystem s, HostedSetupPlan plan, Predicate<String> done) {
        String[][] table = steps(s, plan);
        for (int i = 0; i < table.length; i++) {
            if (!done.test(table[i][0])) {
                return needFrom(s, plan, i);
            }
        }
        return 0;
    }

    /** Bytes needed free when the step with index @i of the table begins (see needBytes). */
    static long needFrom(HostedSystem s, HostedSetupPlan plan, int i) {
        String[][] table = steps(s, plan);
        double gb = s.ios27() ? addGB(s, plan, table[i][0]) : s.ios7() ? HostedIos7.peakGB(table[i][0]) : 0;
        if (!s.ios27() && !s.ios7()) {
            for (int j = i; j < table.length; j++) {
                gb += addGB(s, plan, table[j][0]);
            }
        }
        return (long) ((gb + MARGIN_GB) * 1e9);
    }

    /**
     * @need (needBytes or needFrom of a setup whose fetch is not done) less the part of the download that is on the disk already: a paused
     * or broken-off download does not need that room a second time. @onDisk counts at most as the whole download.
     */
    static long lessOnDisk(HostedSystem s, HostedSetupPlan plan, long need, long onDisk) {
        return need - Math.min(Math.max(0, onDisk), (long) (addGB(s, plan, "fetch") * 1e9));
    }

    /**
     * The iPhone Duo's @need at its fetch or decrypt (@step; any other: as it is) less what is on the disk already. The two steps end
     * with the decrypted images, and what they have then is what the encrypted files and the images hold on the way (@encrypted and
     * @images, allocated bytes: a paused download, a decrypt that was stopped half way, images that were put there from a PC).
     */
    static long lessMade(HostedSetupPlan plan, long need, String step, long encrypted, long images) {
        long have = Math.max(0, encrypted) + Math.max(0, images), decrypt = (long) (decryptGB(plan) * 1e9);
        if ("fetch".equals(step)) {
            return need - Math.min(have, (long) (addGB(HostedSystem.DUO, plan, "fetch") * 1e9) + decrypt);
        }
        if ("decrypt".equals(step)) {
            long before = 0;
            for (HostedSetupPlan.Member m : plan.members) {
                before += m.aea ? m.bytes : 0;
            }
            return need - Math.min(Math.max(0, have - before), decrypt);
        }
        return need;
    }

    /** The words of "not enough room", with the numbers; an own answer (OwnAnswer.NO_ROOM starts it). */
    static String noRoom(long freeBytes, long needBytes, String then) {
        return String.format(Locale.ROOT, OwnAnswer.NO_ROOM + " %.1f GB free, about %.1f GB needed. Free some space, then tap %s.",
                freeBytes / 1e9, needBytes / 1e9, then);
    }

    // -- the service's words ----------------------------------------------------------------------------------------

    /** The notification's title of a setup run of @s, running or @done. iOS 27's are the old ones. */
    static String title(HostedSystem s, boolean done) {
        if (done) {
            return Texts.get(R.string.hosted_setup_title_done, s.name);
        }
        return Texts.get(s.ios27() ? R.string.hosted_setup_title_installing : R.string.home_setup_setting_up_status, s.name);
    }

    /** "the iOS 27 setup" and "the macOS update": what runs, for the app's own end (AppExit). */
    static String setupName(HostedSystem s, boolean update) {
        return "the " + (s.ios27() ? "iOS 27" : s.name) + (update ? " update" : " setup");
    }

    /** What a screen calls the install that runs when it is not its own: the target's system ("iOS 16", "iOS 26 or watchOS", "macOS"). */
    static String installName(String target) {
        HostedSystem h = SetupService.hostedTarget(target);
        return h != null ? h.name : "a26".equals(target) ? "iOS 26 or watchOS" : "iOS 16";
    }

    // -- the setup page's section -----------------------------------------------------------------------------------

    static String sectionName(HostedSystem s) {
        return Texts.get(R.string.hosted_setup_section_name, s.name);
    }

    /** The section's first Details paragraph. iOS 27's is the one the screen always had. */
    static String details(HostedSystem s, HostedSetupPlan plan) {
        if (s.ios27()) {
            return "iOS 27.0.1 for the hosted mode, from Apple's own servers: about 11.4 GB to download. The phone decrypts "
                    + "the OS images itself, makes their hash lists and checks every file against Apple's pins, then fetches OneiOS's helper "
                    + "files (37 MB) and makes iOS's Data seed; the set it makes is about 17 GB. The last piece is the kernel "
                    + "collection: the phone makes it from Apple's own kernelcache with another helper file (40 MB); or, if you prefer, "
                    + "choose a kernel built on a PC when the setup asks. Experimental: tried on the Galaxy S25 Ultra so far. "
                    + "Keep the phone on its charger; you can use it meanwhile.";
        }
        if (s.ios7()) {
            return (plan == null ? s.name : plan.os + " " + plan.version) + " for the hosted mode, from Apple's own servers"
                    + (plan == null ? "" : ": about " + gb(plan.downloadBytes()) + " to download") + ". Apple's disk image is encrypted "
                    + "and the app has no key for it: you fill the key in when you tap Set up. The phone opens the image, makes the set "
                    + "of it with our graphics engine and patch list (about 2 GB), then makes the kernel collection with a helper file "
                    + "and a kernelcache of iOS 27.0.1 (23 MB, from Apple too). If you have Apple's IPSW file already, choose it here "
                    + "instead of the download. Experimental. Keep the phone on its charger; you can use it meanwhile.";
        }
        if (s.vision()) {
            return "visionOS 27.2 for the hosted mode, from Apple's own servers: about 12.6 GB to download (the Vision Pro's restore "
                    + "file, and the rooms out of Apple's visionOS Simulator Runtime). The phone decrypts the OS image itself, checks every "
                    + "file against Apple's pins, takes the rooms and makes the Data seed; about 23 GB must be free while it works, and the "
                    + "set it makes is about 19 GB. The last piece is the kernel collection: the phone makes it with a helper file and a "
                    + "kernelcache of iOS 27.0.1. It needs an Adreno GPU: visionOS has no CPU drawing. Experimental: run on the Galaxy "
                    + "S25 Ultra only. Keep the phone on its charger; you can use it meanwhile.";
        }
        if (s.own()) {
            long own = 0;
            if (plan != null) {
                for (HostedSetupPlan.FileSpec f : plan.files) {
                    own += f.size;
                }
            }
            return (plan == null ? s.name : plan.os + " " + plan.version) + " for the hosted mode, from Apple's own servers"
                    + (plan == null ? "" : ": about " + gb(plan.downloadBytes()) + " to download") + ". The phone "
                    + (s.ios16() ? "turns the OS disk image into its volume" : "decrypts the OS image") + " itself, makes the hash lists and checks "
                    + "every file against Apple's pins, then makes the Data seed"
                    + (own > 0 ? "; the set it makes is about " + Math.round(own / 1e9) + " GB" : "") + ". The last piece is the kernel "
                    + "collection: the phone makes it with a helper file and a kernelcache of iOS 27.0.1 (23 MB, from Apple too), or, if you "
                    + "prefer, choose a kernel built on a PC when the setup asks. Experimental. Keep the phone on its charger; you can use it meanwhile.";
        }
        if (s.duo()) {
            return "The iPhone Duo" + (plan == null ? "" : ", " + plan.os + " " + plan.version + ",") + " for the hosted mode, from Apple's own servers"
                    + (plan == null ? "" : ": about " + gb(plan.downloadBytes()) + " to download") + ". The phone decrypts the OS images "
                    + "itself, makes their hash lists and checks every file against Apple's pins, then fetches OneiOS's helper files (37 MB) "
                    + "and makes the Data seed" + (plan == null ? "" : "; the set it makes is about " + Math.round(setBytes(plan) / 1e9) + " GB")
                    + ". Then it makes the iPhone Duo's identity from Apple's device tree and its kernel collection from Apple's own kernelcache, "
                    + "with another helper file" + (plan == null || plan.kernelKit == null ? "" : " (" + Math.round(plan.kernelKit.kit.size / 1e6) + " MB)")
                    + ". Experimental: tried on the Galaxy S25 Ultra so far. Keep the phone on its charger; you can use it meanwhile.";
        }
        long set = 0;
        if (plan != null) {
            for (HostedSetupPlan.FileSpec f : plan.files) {
                set += f.size;
            }
            set += plan.seed.plainBytes;
        }
        return (plan == null ? s.name : plan.os + " " + plan.version) + " for the hosted mode, from Apple's own servers"
                + (plan == null ? "" : ": about " + gb(plan.downloadBytes()) + " to download") + ". The phone decrypts the OS image itself, "
                + "makes its hash list and checks every file against Apple's pins, then makes the Mac's Data "
                + "seed for the account you write when you tap Set up" + (set > 0 ? "; the set it makes is about " + Math.round(set / 1e9) + " GB" : "")
                + ". The last piece is the kernel collection: the phone makes it from Apple's own kernelcache with a helper file, or, "
                + "if you prefer, choose a kernel built on a PC when the setup asks. Experimental. Keep the phone on its charger; you can use "
                + "it meanwhile.";
    }

    /** The bytes of the plan's images and its seed. */
    private static long setBytes(HostedSetupPlan plan) {
        HostedSetupPlan.Expect seed = plan.seed.expectFor(plan.seed.roottweakArgs);
        long n = seed == null ? 0 : seed.seedBytes;
        for (HostedSetupPlan.FileSpec f : plan.files) {
            n += f.size;
        }
        return n;
    }

    /** The section's idle info line. */
    static String idleInfo(HostedSystem s, HostedSetupPlan plan) {
        if (s.ios27()) {
            return Texts.get(R.string.hosted_setup_idle_info_gb, "11.4 GB");
        }
        if (plan == null) {
            return Texts.get(R.string.hosted_setup_idle_info_generic);
        }
        return Texts.get(R.string.hosted_setup_idle_info_gb, gb(plan.downloadBytes() + (plan.rooms == null ? 0 : plan.rooms.download)));
    }

    /** What the setup downloads and how long it takes, as the section's idle info says it: "11.4 GB from Apple, about an hour". */
    static String downloadLine(HostedSystem s, HostedSetupPlan plan) {
        return s.ios27() ? "11.4 GB from Apple, about an hour"
                : (plan == null ? "From Apple" : gb(plan.downloadBytes() + (plan.rooms == null ? 0 : plan.rooms.download)) + " from Apple") + ", about an hour";
    }

    /** "macOS is on: turn it off before the setup." */
    static String isOn(HostedSystem on) {
        return Texts.get(R.string.hosted_setup_system_is_on, on.name);
    }

    /** The setup page's line under the actions while the system's data is on the phone and its set is not. */
    static String storeNote(HostedSystem s, long storeBytes) {
        if (s.ios27()) {
            return HostedStoreSeed.setupNote(storeBytes);
        }
        if (s.duo()) {
            return "The iPhone Duo's data" + (storeBytes > 0 ? " (" + HostedData.size(storeBytes) + ")" : "")
                    + " is still on this phone. Set up makes the set again and the data is used as it is.";
        }
        if (s.own()) {
            return "The " + s.name + " data" + (storeBytes > 0 ? " (" + HostedData.size(storeBytes) + ")" : "")
                    + " is still on this phone. Set up makes the set again and the data is used as it is.";
        }
        return "The Mac's data" + (storeBytes > 0 ? " (" + HostedData.size(storeBytes) + ")" : "") + " is still on this phone. Set up goes on only "
                + "when it can make the set for the account that data was made with; if it cannot, it says so before it fetches anything and "
                + "changes nothing. Erasing the Mac (its menu on the home screen) is the way to a new account.";
    }

    /** The Remove dialog's text. */
    static String removeText(HostedSystem s, String size, boolean storeThere, long storeBytes) {
        if (s.ios27()) {
            return HostedStoreSeed.removeText(size, storeThere, storeBytes);
        }
        String data = storeBytes > 0 ? " (" + HostedData.size(storeBytes) + " of data)" : "";
        if (s.vision()) {
            return "The image set (" + size + ") is deleted from this phone: its OS image, kernel, GPU plug-in and rooms, a set put here "
                    + "from a PC too." + (storeThere ? " The visionOS data" + data + " stays." : "")
                    + " Set up makes a set again from Apple's servers and this app's pins (about 12.6 GB to download)."
                    + (storeThere ? " If that set is not the one the data was started from, visionOS would erase the data: the app asks "
                    + "before such a start." : "");
        }
        if (s.own() || s.duo()) {
            return "The image set (" + size + ") is deleted from this phone." + (storeThere ? " The " + s.name + " data" + data + " stays." : "")
                    + " Set up makes the set again from Apple's servers.";
        }
        if (!storeThere) {
            return "The image set (" + size + ") is deleted from this phone, with the account you chose for the Mac. There is no Mac data on it. "
                    + "Set up makes the set again from Apple's servers.";
        }
        return "The image set (" + size + ") is deleted from this phone. The Mac" + data + " stays, and so does the account it was made "
                + "with, but the files it was started from go with the set. Set up makes the set again for that account.";
    }
}
