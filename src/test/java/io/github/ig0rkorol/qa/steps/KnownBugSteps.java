package io.github.ig0rkorol.qa.steps;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import io.github.ig0rkorol.qa.pages.MainPage;
import io.github.ig0rkorol.qa.pages.PaywallPage;
import io.github.ig0rkorol.qa.pages.PaywallPage.Button;
import io.github.ig0rkorol.qa.visual.ContrastChecker;
import io.cucumber.java.en.Then;

/**
 * Steps for {@code @known-bug} scenarios. Each one asserts that the reported bug is
 * <b>still present</b>: the scenario is green while the bug exists and turns red with
 * "seems fixed" once it is fixed — the signal to turn it into a normal regression check.
 */
public class KnownBugSteps {

    private static final String FIXED = "%s seems fixed — move this scenario out of @known-bug and assert the correct behaviour";

    private final PaywallPage paywall;
    private final MainPage main;

    public KnownBugSteps(PaywallPage paywall, MainPage main) {
        this.paywall = paywall;
        this.main = main;
    }

    @Then("BUG-1 is still present: a second paywall is still shown after one Back")
    public void bug1() {
        paywall.waitShown();
        paywall.back();
        assertThat(paywall.isShown(Duration.ofSeconds(2))).as(FIXED, "BUG-1").isTrue();
    }

    @Then("BUG-2 is still present: the paywall is gone after rotation")
    public void bug2() {
        assertThat(paywall.isShown(Duration.ofSeconds(3))).as(FIXED, "BUG-2").isFalse();
    }

    @Then("BUG-3 is still present: {string} is not fully visible")
    public void bug3(String label) {
        paywall.waitShown();
        assertThat(paywall.isFullyVisible(Button.fromLabel(label))).as(FIXED, "BUG-3").isFalse();
    }

    @Then("BUG-7 is still present: the title of {string} is unreadable")
    public void bug7(String row) {
        double ratio = ContrastChecker.textContrastRatio(main.rowTitleScreenshot(row));
        assertThat(ratio).as(FIXED + " (contrast now %.2f:1)", "BUG-7", ratio)
                .isLessThan(ContrastChecker.WCAG_AA_TEXT);
    }
}
