package com.asoft.ios;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;

/**
 * "Remove macOS from this phone": the image set and the Mac's data in one go, from the macOS card's menu. The words and the
 * deleting are here, free of Android, so that a JVM test can check them (HostedMacRemoveTest); the question and the job are
 * MacHomeSystem's.
 */
final class HostedMacRemove {
    private HostedMacRemove() {
    }

    static String menuItem() {
        return Texts.get(R.string.hosted_mac_remove_menu_item);
    }

    static String title() {
        return Texts.get(R.string.hosted_mac_remove_title);
    }

    static String yes() {
        return Texts.get(R.string.hosted_mac_remove_confirm_button);
    }

    static String keep() {
        return Texts.get(R.string.vision_vr_keep_button);
    }

    private static final int DOWNLOAD_GB = 14;

    /** The question: @size is what goes (null = not known), @dataBytes what the Mac's data takes (0 or less: none), @extra a paragraph after it (or ""). */
    static String text(String size, long dataBytes, String extra) {
        String t;
        if (dataBytes > 0) {
            t = size == null
                    ? Texts.get(R.string.hosted_mac_remove_with_data_message, HostedData.size(dataBytes), DOWNLOAD_GB)
                    : Texts.get(R.string.hosted_mac_remove_with_data_sized_message, size, HostedData.size(dataBytes), DOWNLOAD_GB);
        } else {
            t = size == null
                    ? Texts.get(R.string.hosted_mac_remove_no_data_message, DOWNLOAD_GB)
                    : Texts.get(R.string.hosted_mac_remove_no_data_sized_message, size, DOWNLOAD_GB);
        }
        return extra == null || extra.isEmpty() ? t : t + "\n\n" + extra;
    }

    /** What the toast says when the job is done: @freed bytes (-1 = not known), @left entries that could not be deleted. */
    static String done(long freed, int left) {
        if (left > 0) {
            return Texts.plural(R.plurals.hosted_mac_remove_leftover_toast, left, left);
        }
        return freed >= 0 ? Texts.get(R.string.hosted_mac_remove_done_freed_toast, HostedData.size(freed))
                : Texts.get(R.string.hosted_mac_remove_done_toast);
    }

    /**
     * Deletes @f and everything under it without following symbolic links (a link goes itself, never what it points to).
     * Returns how many entries are still there afterwards: 0 when @f is gone or was never there.
     */
    static int deleteAll(File f) {
        if (!Files.exists(f.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            return 0;
        }
        if (Files.isDirectory(f.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) {
                    deleteAll(k);
                }
            }
        }
        try {
            Files.deleteIfExists(f.toPath());
        } catch (IOException | RuntimeException e) {
            // counted below
        }
        return count(f);
    }

    /** The entries of @f still there (itself included), links not followed. */
    private static int count(File f) {
        if (!Files.exists(f.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            return 0;
        }
        int n = 1;
        if (Files.isDirectory(f.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) {
                    n += count(k);
                }
            }
        }
        return n;
    }
}
