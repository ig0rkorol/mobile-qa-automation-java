package io.github.ig0rkorol.qa.device;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import io.github.ig0rkorol.qa.config.Settings;

/**
 * Thin adb wrapper for what Appium does not expose well: per-test logcat windows,
 * process state and device-level toggles (network).
 */
@Component
public class Adb {

    private final String adbBinary;
    private final String serial;

    public Adb(Settings settings) {
        this.adbBinary = findAdb();
        this.serial = settings.deviceSerial().isBlank() ? firstDevice() : settings.deviceSerial();
    }

    public String serial() { return serial; }

    public String shell(String command) {
        return run("shell", command).strip();
    }

    /** Device clock in logcat's {@code -T} format — cuts a per-scenario log window
     *  (more reliable than {@code logcat -c}, which sometimes fails on emulators). */
    public String deviceTime() {
        return shell("date +'%m-%d %H:%M:%S.000'");
    }

    public String logcatSince(String since) {
        return run("logcat", "-d", "-v", "threadtime", "-T", since);
    }

    public String pidOf(String pkg) {
        return shell("pidof " + pkg);
    }

    /** Resumed activity straight from the system, e.g. "com.pkg/.SplashActivity" (fast, no Appium round trip). */
    public String resumedActivity() {
        String line = shell("dumpsys activity activities | grep -m1 mResumedActivity");
        String[] parts = line.split("\\s+");
        return parts.length >= 4 ? parts[3] : "";
    }

    public void pressBack() {
        shell("input keyevent 4");
    }

    public void setNetwork(boolean enabled) {
        String state = enabled ? "enable" : "disable";
        shell("svc wifi " + state);
        shell("svc data " + state);
    }

    /** Current system theme: "yes" (dark), "no" (light), "auto" or "custom". */
    public String nightMode() {
        String out = shell("cmd uimode night");
        return out.substring(out.lastIndexOf(':') + 1).strip();
    }

    public void setNightMode(String mode) {
        shell("cmd uimode night " + mode);
    }

    /** Fallback screenshot when the Appium session itself is broken. */
    public void screenshot(Path target) throws IOException {
        Process p = new ProcessBuilder(adbBinary, "-s", serial, "exec-out", "screencap", "-p").start();
        Files.write(target, p.getInputStream().readAllBytes());
    }

    private String run(String... args) {
        List<String> cmd = new ArrayList<>(List.of(adbBinary, "-s", serial));
        cmd.addAll(Arrays.asList(args));
        return exec(cmd);
    }

    private static String exec(List<String> cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(false).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor(60, TimeUnit.SECONDS);
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("adb failed: " + cmd, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("adb interrupted: " + cmd, e);
        }
    }

    private String firstDevice() {
        return exec(List.of(adbBinary, "devices")).lines()
                .skip(1)
                .filter(l -> l.strip().endsWith("device"))
                .map(l -> l.split("\\s+")[0])
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No Android device/emulator connected (adb devices is empty)"));
    }

    private static String findAdb() {
        for (String env : List.of("ANDROID_HOME", "ANDROID_SDK_ROOT")) {
            String sdk = System.getenv(env);
            if (sdk != null && Files.isExecutable(Path.of(sdk, "platform-tools", "adb"))) {
                return Path.of(sdk, "platform-tools", "adb").toString();
            }
        }
        return "adb";
    }
}
