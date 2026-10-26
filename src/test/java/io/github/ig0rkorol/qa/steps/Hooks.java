package io.github.ig0rkorol.qa.steps;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.stream.Collectors;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.github.ig0rkorol.qa.ai.BugReportDrafter;
import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.device.Adb;
import io.github.ig0rkorol.qa.diagnostics.FailureArtifacts;
import io.github.ig0rkorol.qa.driver.AppControl;
import io.github.ig0rkorol.qa.health.HealthChecker;

/**
 * Per-scenario safety nets:
 * <ul>
 *   <li>cuts a logcat window for the scenario;</li>
 *   <li>fails the scenario on a crash / ANR of the app even if all steps passed;</li>
 *   <li>on failure saves screenshot, logcat, UI tree, attaches them to the Allure report
 *       and adds an AI bug-report draft (if enabled);</li>
 *   <li>restores device state the scenario changed (rotation, network, theme).</li>
 * </ul>
 */
public class Hooks {

    private final ScenarioState state;
    private final Adb adb;
    private final AppControl app;
    private final FailureArtifacts artifacts;
    private final BugReportDrafter drafter;
    private final Settings settings;

    public Hooks(ScenarioState state, Adb adb, AppControl app, FailureArtifacts artifacts,
                 BugReportDrafter drafter, Settings settings) {
        this.state = state;
        this.adb = adb;
        this.app = app;
        this.artifacts = artifacts;
        this.drafter = drafter;
        this.settings = settings;
    }

    @Before
    public void startLogcatWindow() {
        state.logcatStart = adb.deviceTime();
    }

    @After
    public void checkHealthCollectArtifactsAndRestore(Scenario scenario) throws IOException {
        String logcat = adb.logcatSince(state.logcatStart);
        List<HealthChecker.Issue> issues = state.crashExpected
                ? List.of()
                : HealthChecker.findIssues(logcat, settings.appPackage());

        try {
            if (scenario.isFailed() || !issues.isEmpty()) {
                collect(scenario, logcat, issues);
            }
        } finally {
            restoreDevice();
        }

        if (!issues.isEmpty()) {
            throw new AssertionError("App health check failed (" + issues.size() + " issue(s)):\n"
                    + issues.stream().map(Object::toString).collect(Collectors.joining("\n\n")));
        }
    }

    private void collect(Scenario scenario, String logcat, List<HealthChecker.Issue> issues) throws IOException {
        String id = scenario.getId();
        String error = ScenarioJournal.error(id)
                + (issues.isEmpty() ? "" : "\n\nApp health issues:\n" + issues);
        FailureArtifacts.Saved saved = artifacts.collect(scenario.getName(), logcat, error);

        scenario.attach(Files.readAllBytes(saved.screenshot()), "image/png", "screenshot");
        scenario.attach(Files.readString(saved.appLogcat()), "text/plain", "logcat (app)");
        scenario.attach(logcat, "text/plain", "logcat (full)");
        if (saved.pageSource() != null) {
            scenario.attach(Files.readString(saved.pageSource()), "application/xml", "UI hierarchy");
        }

        // Known bugs already have a report in BUGS.md — no AI draft (and no API cost) on every run.
        if (!scenario.getSourceTagNames().contains("@known-bug")) {
            String gherkin = "Scenario: " + scenario.getName() + "\n" + ScenarioJournal.steps(id);
            drafter.draft(gherkin, saved)
                    .ifPresent(draft -> scenario.attach(draft, "text/markdown", "AI bug-report draft (advisory)"));
        }
        scenario.log("Artifacts: " + saved.dir());
    }

    private void restoreDevice() {
        try {
            app.resetOrientation();
        } catch (RuntimeException ignored) {
            // session may be gone after a crash; the next scenario cold-starts the app anyway
        }
        if (state.networkDisabled) {
            adb.setNetwork(true);
        }
        if (state.originalNightMode != null) {
            String m = state.originalNightMode;
            adb.setNightMode(List.of("yes", "no", "auto").contains(m) ? m : "auto");
        }
    }
}
