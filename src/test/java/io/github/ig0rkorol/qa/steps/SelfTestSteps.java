package io.github.ig0rkorol.qa.steps;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.support.ui.FluentWait;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.device.Adb;
import io.github.ig0rkorol.qa.health.HealthChecker;
import io.github.ig0rkorol.qa.health.HealthChecker.Issue;

/** Proves the crash guard works end-to-end on a real device/emulator. */
public class SelfTestSteps {

    private final Adb adb;
    private final ScenarioState state;
    private final Settings settings;

    public SelfTestSteps(Adb adb, ScenarioState state, Settings settings) {
        this.adb = adb;
        this.state = state;
        this.settings = settings;
    }

    @When("the app crashes")
    public void theAppCrashes() {
        adb.shell("am crash " + settings.appPackage());
    }

    @Then("the crash guard reports a crash of the app")
    public void theCrashGuardReportsACrash() {
        List<Issue> issues = new FluentWait<>(adb)
                .withTimeout(Duration.ofSeconds(10))
                .pollingEvery(Duration.ofMillis(500))
                .until(a -> {
                    List<Issue> found = HealthChecker.findIssues(a.logcatSince(state.logcatStart), settings.appPackage());
                    return found.isEmpty() ? null : found;
                });
        assertThat(issues).extracting(Issue::kind).contains(HealthChecker.Kind.CRASH);
        state.crashExpected = true; // the hook must not fail this scenario for the intended crash
    }
}
