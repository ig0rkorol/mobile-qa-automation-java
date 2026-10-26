package io.github.ig0rkorol.qa.diagnostics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.openqa.selenium.OutputType;
import org.springframework.stereotype.Component;

import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.device.Adb;
import io.github.ig0rkorol.qa.driver.DriverManager;

/** Saves screenshot, full + app-only logcat and UI hierarchy for a failed scenario. */
@Component
public class FailureArtifacts {

    /** Paths of what was saved; {@code null} when an item could not be captured. */
    public record Saved(Path dir, Path screenshot, Path logcat, Path appLogcat, Path pageSource) {
    }

    private final Settings settings;
    private final Adb adb;
    private final DriverManager drivers;

    public FailureArtifacts(Settings settings, Adb adb, DriverManager drivers) {
        this.settings = settings;
        this.adb = adb;
        this.drivers = drivers;
    }

    public Saved collect(String scenarioName, String logcat, String error) throws IOException {
        Path dir = settings.artifactsDir().resolve(safeName(scenarioName));
        Files.createDirectories(dir);

        Path screenshot = dir.resolve("screenshot.png");
        try {
            Files.write(screenshot, drivers.driver().getScreenshotAs(OutputType.BYTES));
        } catch (RuntimeException sessionBroken) {
            adb.screenshot(screenshot);
        }

        Path full = Files.writeString(dir.resolve("logcat.txt"), logcat);
        Path app = Files.writeString(dir.resolve("logcat_app.txt"), appLines(logcat));

        Path pageSource = null;
        try {
            pageSource = Files.writeString(dir.resolve("page_source.xml"), drivers.driver().getPageSource());
        } catch (RuntimeException ignored) {
            // session may be gone after a crash
        }
        Files.writeString(dir.resolve("error.txt"), error == null ? "" : error);
        return new Saved(dir, screenshot, full, app, pageSource);
    }

    /** Lines from the app's processes during the scenario + system lines that mention the package. */
    private String appLines(String logcat) {
        String pkg = settings.appPackage();
        Matcher m = Pattern.compile("Start proc (\\d+):" + Pattern.quote(pkg)).matcher(logcat);
        Set<String> pids = new java.util.HashSet<>();
        while (m.find()) {
            pids.add(m.group(1));
        }
        String current = adb.pidOf(pkg);
        if (!current.isBlank()) {
            pids.add(current);
        }
        return logcat.lines()
                .filter(l -> l.contains(pkg) || pids.stream().anyMatch(p -> l.matches("^\\S+ \\S+\\s+" + p + "\\s.*")))
                .collect(Collectors.joining("\n"));
    }

    public static String safeName(String name) {
        String s = name.replaceAll("[^A-Za-z0-9_.-]+", "_").replaceAll("^_+|_+$", "");
        return s.length() > 120 ? s.substring(0, 120) : s;
    }
}
