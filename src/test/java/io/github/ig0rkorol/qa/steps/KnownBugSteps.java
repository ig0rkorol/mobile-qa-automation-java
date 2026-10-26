package io.github.ig0rkorol.qa.steps;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import io.cucumber.java.en.Then;
import io.github.ig0rkorol.qa.pages.PaywallPage;
import io.github.ig0rkorol.qa.pages.PaywallPage.Button;

/**
 * Correct-behaviour checks used by the {@code @known-bug} scenarios (BUG-1/2/3; BUG-7 reuses the
 * contrast step). They fail while the bug is present; {@link KnownBugReportListener} files those
 * failures under "Known bugs — still present" and {@code scripts/known_bug_gate.py} keeps CI green
 * for them, red for anything new.
 */
public class KnownBugSteps {

    private final PaywallPage paywall;

    public KnownBugSteps(PaywallPage paywall) {
        this.paywall = paywall;
    }

    @Then("one Back closes the paywall")
    public void oneBackClosesThePaywall() {
        paywall.waitShown();
        paywall.back();
        assertThat(paywall.isShown(Duration.ofSeconds(2)))
                .as("a second paywall is still shown after one Back (two dialogs were stacked)")
                .isFalse();
    }

    @Then("the paywall is still shown")
    public void thePaywallIsStillShown() {
        assertThat(paywall.isShown(Duration.ofSeconds(3))).as("paywall disappeared after rotation").isTrue();
    }

    @Then("{string} is fully visible on the paywall")
    public void isFullyVisible(String label) {
        paywall.waitShown();
        assertThat(paywall.isFullyVisible(Button.fromLabel(label)))
                .as("'%s' is clipped or not on screen", label)
                .isTrue();
    }
}
