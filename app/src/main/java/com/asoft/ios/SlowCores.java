package com.asoft.ios;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Whether the helper VM of a setup may run on the phone's slow cores only: Android gives an app the slow cores when the
 * screen sleeps, and a setup then runs several times slower (SetupService.checkCores says so on the screens and in the
 * notification). Pure but for readCapacity, so a JVM test covers the rest (SlowCoresTest).
 */
final class SlowCores {
    private SlowCores() {}

    /** The kernel's cpu_capacity of core @cpu (1024 = the fastest), -1 when it cannot be read. */
    static int readCapacity(int cpu) {
        try {
            return Integer.parseInt(new String(java.nio.file.Files.readAllBytes(new File("/sys/devices/system/cpu/cpu" + cpu + "/cpu_capacity").toPath())).trim());
        } catch (IOException | RuntimeException e) {
            return -1;
        }
    }

    /** The best capacity among the phone's cores (cpu0 to cpu63), -1 when none can be read. */
    static int bestCapacity(IntUnaryOperator capacityOf) {
        int best = -1;
        for (int i = 0; i < 64; i++) {
            best = Math.max(best, capacityOf.applyAsInt(i));
        }
        return best;
    }

    /** The cores of a cpuset list like "0-1,4-5" in order; null when it is none ("-" is NativeCpu.cpusOf's word for unreadable). */
    private static List<Integer> parseCores(String list) {
        if (list == null) {
            return null;
        }
        List<Integer> out = new ArrayList<>();
        for (String part : list.trim().split(",", -1)) {
            String[] r = part.trim().split("-", -1);
            try {
                int from = Integer.parseInt(r[0]), to = r.length == 2 ? Integer.parseInt(r[1]) : from;
                if (r.length > 2 || from < 0 || to < from || to > 255) {
                    return null;
                }
                for (int i = from; i <= to; i++) {
                    out.add(i);
                }
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return out;
    }

    /** A core of capacity @c is fast when it has 60 % of the phone's best capacity or more. */
    private static boolean isFast(int c, int bestCapacity) {
        return c * 10 >= bestCapacity * 6;
    }

    /** True when cores 0 to @n - 1 all have a readable capacity and each is fast; false as soon as one cannot be read. */
    static boolean allFast(int n, IntUnaryOperator capacityOf) {
        int best = bestCapacity(capacityOf);
        for (int i = 0; i < n; i++) {
            int c = capacityOf.applyAsInt(i);
            if (c <= 0 || !isFast(c, best)) {
                return false;
            }
        }
        return n > 0;
    }

    /**
     * True when QEMU may run on slow cores only: at least one core of @allowedList has a readable capacity and none of the
     * readable ones is fast. False when the list or the capacities cannot be read, so that a guess never tells the user
     * something untrue.
     */
    static boolean onlySlowCores(String allowedList, IntUnaryOperator capacityOf, int bestCapacity) {
        List<Integer> cores = parseCores(allowedList);
        if (cores == null || cores.isEmpty() || bestCapacity <= 0) {
            return false;
        }
        boolean readable = false;
        for (int core : cores) {
            int c = capacityOf.applyAsInt(core);
            if (c < 0) {
                continue;
            }
            if (isFast(c, bestCapacity)) {
                return false;
            }
            readable = true;
        }
        return readable;
    }

    /** The note while QEMU has slow cores only after the screen went off: read when the user wakes the phone, so in the past. */
    static String slowCoresNote() {
        return Texts.get(R.string.setup_slow_cores_note);
    }

    /**
     * The slow-cores note after a look at the phone (@current: the note so far, null without one). It appears when the
     * screen is off and QEMU may run on slow cores only (Android gives an app the slow cores when the screen sleeps). It
     * stays while the cores stay slow, also once the screen is on again: the user reads it after waking the phone, and
     * the cores come back only with this app in front. It goes when QEMU has a fast core again.
     */
    static String slowCoresNote(String current, boolean screenOn, boolean onlySlow) {
        if (!onlySlow) {
            return null;
        }
        return screenOn ? current : slowCoresNote();
    }
}
