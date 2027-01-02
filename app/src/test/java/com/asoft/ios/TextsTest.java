package com.asoft.ios;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Locale;

/** Texts + TestTexts: JVM tests read English strings straight from res/values/strings.xml, and translations keep button states working. */
public class TextsTest {
    @Test
    public void jvmDefaultReadsStringsXmlAndUnescapes() {
        assertEquals("Cancel", Texts.get(R.string.common_cancel));
        assertEquals(" Start it from the home screen.", Texts.get(R.string.setup_start_tail_message));
        assertEquals("iOS 27's log", Texts.get(R.string.ios_log_share_subject, "iOS 27").replace("iOS 27: ", ""));
        assertEquals("1 record", Texts.plural(R.plurals.settings_logs_records, 1, 1));
        assertEquals("3 records", Texts.plural(R.plurals.settings_logs_records, 3, 3));
        assertTrue(Texts.get(R.string.settings_heat_wait_confirm_message).contains("\"severe\""));
        assertTrue(Texts.get(R.string.settings_heat_wait_confirm_message).contains("\n\n"));
        assertEquals("75%", Texts.get(R.string.controller_percent_value, 75));
    }

    @Test
    public void translatedWordsDoNotBreakHomeButtonsOrSetupStates() {
        Texts.Source fake = new Texts.Source() {
            @Override
            public String string(int id, Object... args) {
                if (id == R.string.onboarding_get_button) {
                    return String.format(Locale.ROOT, "获取 %1$s", args);
                }
                if (id == R.string.mac_home_start_title) {
                    return String.format(Locale.ROOT, "启动 %1$s", args);
                }
                if (id == R.string.setup_title) {
                    return "安装";
                }
                if (id == R.string.setup_hosted_resume_button) {
                    return "继续";
                }
                if (id == R.string.hosted_panel_show_button) {
                    return "查看";
                }
                if (id == R.string.memory_before_start_button) {
                    return "启动";
                }
                return TestTexts.load().string(id, args);
            }

            @Override
            public String plural(int id, int quantity, Object... args) {
                return TestTexts.load().plural(id, quantity, args);
            }
        };
        Texts.use(fake);
        try {
            // SystemLine decides Get/Start from Kind rather than comparing English "Set up"/"Start"
            SystemLine notThere = SystemLine.of(SystemLine.Kind.NOT_THERE, "iOS 27", "", "安装", 0, true, false);
            assertEquals("获取 iOS 27", notThere.button);
            SystemLine ready = SystemLine.of(SystemLine.Kind.READY, "iOS 27", "", "启动", 0, true, false);
            assertEquals("启动 iOS 27", ready.button);

            // HostedHomeState decides setup states from HostedSetupHome.Button rather than comparing English button words
            HostedSetupHome.Facts sf = new HostedSetupHome.Facts();
            sf.system = HostedSystem.MACOS;
            sf.imageProblem = HostedSetupText.NOTHING + ": none";
            HostedHomeState.Facts f = new HostedHomeState.Facts();
            f.checked = true;
            f.setup = HostedSetupHome.line(sf);
            HostedHomeState.State s = HostedHomeState.decide(f);
            assertEquals(SystemLine.Kind.NOT_THERE, s.kind);
            assertEquals("获取 macOS", SystemLine.of(s.kind, "macOS", s.line, s.button, 0, true, s.turnOff).button);

            sf.started = true;
            f.setup = HostedSetupHome.line(sf);
            s = HostedHomeState.decide(f);
            assertEquals(SystemLine.Kind.SETTING_UP, s.kind);
            assertEquals("继续", s.button);

            sf.running = true;
            f.setup = HostedSetupHome.line(sf);
            s = HostedHomeState.decide(f);
            assertEquals(SystemLine.Kind.SETTING_UP, s.kind);
            assertEquals("查看", s.button);
        } finally {
            Texts.use(null);
        }
    }

    @Test
    public void translatedDetailsRowsSplitCleanlyWithFullWidthColon() {
        Texts.Source fake = new Texts.Source() {
            @Override
            public String string(int id, Object... args) {
                if (id == R.string.hosted_setting_menu_item) {
                    return String.format(Locale.ROOT, "%1$s：%2$s…", args);
                }
                if (id == R.string.hosted_bar_slim_title) {
                    return String.format(Locale.ROOT, "侧栏收起时的样式：%1$s", args);
                }
                if (id == R.string.hosted_bar_slim_thin_label) {
                    return "细线";
                }
                if (id == R.string.rooted_frame_rate_row) {
                    return "帧率";
                }
                if (id == R.string.hosted_pacing_title) {
                    return "帧步调";
                }
                if (id == R.string.settings_toggle_off) {
                    return "关";
                }
                return TestTexts.load().string(id, args);
            }

            @Override
            public String plural(int id, int quantity, Object... args) {
                if (id == R.plurals.hosted_mac_remove_leftover_toast) {
                    return String.format(Locale.ROOT, "未能完全移除：macOS 文件夹中仍有 %1$d 个文件。", args);
                }
                return TestTexts.load().plural(id, quantity, args);
            }
        };
        Texts.use(fake);
        try {
            assertArrayEquals(new String[] {"侧栏收起时的样式", "细线"}, DetailText.split(HostedBar.slimMenu(true)));
            assertArrayEquals(new String[] {"帧率", "60 Hz"}, DetailText.split(HostedPrefs.frameRateMenu(true)));
            assertArrayEquals(new String[] {"帧步调", "关"}, DetailText.split(HostedPacing.pacingMenu(0)));
            assertEquals("未能完全移除：macOS 文件夹中仍有 2 个文件。", HostedMacRemove.done(0, 2));
        } finally {
            Texts.use(null);
        }
    }

    @Test
    public void translatedSetupRunStateAndMissingImageWork() {
        Texts.Source fake = new Texts.Source() {
            @Override
            public String string(int id, Object... args) {
                if (id == R.string.setup_run_pause_button) {
                    return "暂停";
                }
                if (id == R.string.setup_run_getting_title) {
                    return String.format(Locale.ROOT, "正在获取 %1$s", args);
                }
                if (id == R.string.setup_run_download_left_status) {
                    return String.format(Locale.ROOT, "已下载 %1$s / %2$s · 预计还需 %3$s", args);
                }
                if (id == R.string.setup_time_minutes) {
                    return String.format(Locale.ROOT, "%1$d 分钟", args);
                }
                if (id == R.string.common_short_months) {
                    return "1月,2月,3月,4月,5月,6月,7月,8月,9月,10月,11月,12月";
                }
                if (id == R.string.setup_state_day) {
                    return String.format(Locale.ROOT, "%2$s%1$d日", args);
                }
                if (id == R.string.setup_state_installed_size_date) {
                    return String.format(Locale.ROOT, "已安装，%1$s，%2$s", args);
                }
                if (id == R.string.hosted_panel_setting_up_progress_status) {
                    return String.format(Locale.ROOT, "%1$s：%2$s", args);
                }
                if (id == R.string.home_setup_not_set_up_status) {
                    return "本机尚未安装";
                }
                if (id == R.string.setup_title) {
                    return "安装";
                }
                if (id == R.string.hosted_setup_panel_detail_missing) {
                    return String.format(Locale.ROOT, "尚未安装 %1$s。“安装”会从 Apple 获取文件（约 %2$d GB）并在本机生成其余内容。", args);
                }
                return TestTexts.load().string(id, args);
            }

            @Override
            public String plural(int id, int quantity, Object... args) {
                return TestTexts.load().plural(id, quantity, args);
            }
        };
        Texts.use(fake);
        try {
            SetupRun.Input in = new SetupRun.Input();
            in.name = "iOS 27";
            in.running = true;
            in.n = 1;
            in.m = 8;
            in.size = 7_400_000_000L;
            in.got = 3_100_000_000L;
            in.mbps = 1.8;
            SetupRun.Model m = SetupRun.of(in);
            assertEquals("正在获取 iOS 27", m.title);
            assertEquals("暂停", m.button);
            assertEquals("已下载 3.1 GB / 7.4 GB · 预计还需 40 分钟", m.left);

            long nov12 = ZonedDateTime.of(2026, 11, 12, 12, 0, 0, 0, ZoneId.systemDefault()).toInstant().toEpochMilli();
            assertEquals("11月12日", SetupState.day(nov12));
            assertEquals("已安装，6.4 GB，11月12日", SetupState.line(true, false, false, null, "6.4 GB", SetupState.day(nov12)));

            HostedSetupHome.Facts sf = new HostedSetupHome.Facts();
            sf.system = HostedSystem.MACOS;
            sf.imageMissing = true;
            sf.imageProblem = "未找到镜像目录";
            HostedSetupHome.Line line = HostedSetupHome.line(sf);
            assertEquals(HostedSetupHome.Button.SET_UP, line.buttonKind);
            assertEquals("安装", line.button);
            String detail = HostedSetupText.panelDetail(HostedSystem.IOS27, false, true, "未找到镜像目录", "/data/hosted27/image");
            assertTrue(detail, detail.startsWith("尚未安装 iOS 27。") && !detail.contains("/data/hosted27/image"));
        } finally {
            Texts.use(null);
        }
    }

    @Test
    public void translatedChildProcessLimitAndAdbReachWork() {
        Texts.Source fake = new Texts.Source() {
            @Override
            public String string(int id, Object... args) {
                if (id == R.string.hosted_adb_no_wifi) {
                    return "手机未连接无线调试所需的 Wi-Fi";
                }
                if (id == R.string.hosted_limit_pairing_unreachable) {
                    return String.format(Locale.ROOT, "此应用已配对无线调试，但当前无法连接（%1$s）", args);
                }
                if (id == R.string.hosted_limit_lift_offer_unreachable) {
                    return String.format(Locale.ROOT, "%1$s。请先处理（打开 Wi-Fi，并在开发者选项中打开无线调试），然后点击“重新检查”。", args);
                }
                return TestTexts.load().string(id, args);
            }

            @Override
            public String plural(int id, int quantity, Object... args) {
                return TestTexts.load().plural(id, quantity, args);
            }
        };
        Texts.use(fake);
        try {
            HostedAdbReach.Facts af = new HostedAdbReach.Facts();
            af.paired = true;
            af.wifi = 0;
            String offer = HostedLimitText.liftOffer(true, HostedAdbReach.cannot(af));
            assertTrue(offer, offer.startsWith("此应用已配对无线调试，但当前无法连接（手机未连接无线调试所需的 Wi-Fi）。"));
        } finally {
            Texts.use(null);
        }
    }
}
