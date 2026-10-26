package io.github.ig0rkorol.qa.steps;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.openqa.selenium.WebElement;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.ig0rkorol.qa.pages.MainPage;
import io.github.ig0rkorol.qa.pages.PaywallPage;
import io.github.ig0rkorol.qa.pages.PaywallPage.Button;

public class PaywallSteps {

    private final MainPage main;
    private final PaywallPage paywall;

    public PaywallSteps(MainPage main, PaywallPage paywall) {
        this.main = main;
        this.paywall = paywall;
    }

    @When("the user taps Download on {string}")
    public void tapDownload(String row) {
        main.tapDownload(row);
    }

    @When("the user double taps Download on {string}")
    public void doubleTapDownload(String row) {
        main.doubleTapDownload(row);
    }

    @Then("the paywall is shown")
    public void thePaywallIsShown() {
        paywall.waitShown();
    }

    @Then("the paywall title is {string}")
    public void thePaywallTitleIs(String title) {
        assertThat(paywall.waitShown().title()).isEqualTo(title);
    }

    @Then("the paywall message mentions {string}")
    public void thePaywallMessageMentions(String text) {
        assertThat(paywall.message()).contains(text);
    }

    @Then("the paywall buttons are shown and enabled:")
    public void thePaywallButtonsAreShownAndEnabled(List<String> labels) {
        for (String label : labels) {
            WebElement button = paywall.button(Button.fromLabel(label));
            assertThat(button.isDisplayed() && button.isEnabled()).as("%s is usable", label).isTrue();
        }
    }

    @When("the user taps {string} on the paywall")
    public void tapOnPaywall(String label) {
        paywall.waitShown().tap(Button.fromLabel(label));
    }

    @When("the user dismisses the paywall by {string}")
    public void dismissPaywall(String how) {
        paywall.waitShown();
        switch (how) {
            case "tapping Not now" -> paywall.tap(Button.NOT_NOW);
            case "pressing Back" -> paywall.back();
            case "tapping outside" -> paywall.tapOutside();
            default -> throw new IllegalArgumentException("Unknown way to dismiss the paywall: " + how);
        }
    }

    @Then("the toast {string} is shown")
    public void theToastIsShown(String text) {
        assertThat(paywall.waitToast(text)).isEqualTo(text);
    }

    @Then("the paywall is closed")
    public void thePaywallIsClosed() {
        paywall.waitClosed();
    }

    @When("the user presses Back")
    public void pressBack() {
        paywall.back();
    }
}
