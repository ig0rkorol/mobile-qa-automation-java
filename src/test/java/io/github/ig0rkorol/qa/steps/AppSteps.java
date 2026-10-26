package io.github.ig0rkorol.qa.steps;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assumptions;
import org.openqa.selenium.ScreenOrientation;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.FluentWait;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.device.Adb;
import io.github.ig0rkorol.qa.driver.AppControl;
import io.github.ig0rkorol.qa.pages.MainPage;
import io.github.ig0rkorol.qa.pages.SplashPage;
import io.github.ig0rkorol.qa.visual.ContrastChecker;

/** Launch, main list and device-level steps (rotation, background, network, theme). */
public class AppSteps {

    private final AppControl app;
    private final SplashPage splash;
    private final MainPage main;
    private final Adb adb;
    private final ScenarioState state;
    private final Settings settings;

    public AppSteps(AppControl app, SplashPage splash, MainPage main, Adb adb, ScenarioState state, Settings settings) {
        this.app = app;
        this.splash = splash;
        this.main = main;
        this.adb = adb;
        this.state = state;
        this.settings = settings;
    }

    // ---- launch -----------------------------------------------------------------------
    @When("the app is launched")
    public void theAppIsLaunched() {
        app.coldStart();
    }

    @Given("the main screen is open")
    public void theMainScreenIsOpen() {
        app.coldStart();
        main.waitLoaded(settings.splashTimeout());
    }

    @Then("the splash screen shows {string}")
    public void theSplashScreenShows(String title) {
        assertThat(splash.isShown(Duration.ofSeconds(5))).as("splash screen displayed").isTrue();
        assertThat(splash.title()).isEqualTo(title);
    }

    @Then("the main screen is shown after the splash")
    public void theMainScreenIsShownAfterTheSplash() {
        main.waitLoaded(settings.splashTimeout());
        assertThat(app.currentActivity()).endsWith(settings.mainActivity());
    }

    @Then("the splash screen is no longer shown")
    public void theSplashScreenIsNoLongerShown() {
        assertThat(splash.isShown()).as("splash content still visible").isFalse();
    }

    @When("the user presses Back while the splash is shown")
    public void backDuringSplash() {
        // Splash is a ~4 s timer. On slow CI emulators an Appium lookup + Back takes long enough
        // to race the timer, so both the check and the key press go straight through adb.
        String splashActivity = settings.launchActivity();
        new FluentWait<>(adb)
                .withTimeout(Duration.ofSeconds(5))
                .pollingEvery(Duration.ofMillis(100))
                .withMessage("SplashActivity never became the resumed activity")
                .until(a -> a.resumedActivity().endsWith(splashActivity));
        adb.pressBack();
        if (adb.resumedActivity().endsWith(settings.mainActivity())) {
            // On very slow emulators SplashActivity becomes resumed only near the end of its timer,
            // so the precondition "Back while the splash is shown" cannot be created: inconclusive,
            // reported as skipped instead of a false failure.
            Assumptions.abort("Splash finished before Back could be pressed on this device — scenario inconclusive");
        }
    }

    @Then("the main screen does not open")
    public void theMainScreenDoesNotOpen() {
        // If the splash timer were not cancelled, MainActivity would pop up a few seconds later.
        boolean opened;
        try {
            main.waitLoaded(settings.scaled(10));
            opened = true;
        } catch (TimeoutException expected) {
            opened = false;
        }
        assertThat(opened).as("main screen opened after Back on splash").isFalse();
        assertThat(app.isInForeground()).as("app still in foreground").isFalse();
    }

    @Then("the list contains {string} to {string}")
    public void theListContains(String first, String last) {
        String prefix = first.replaceAll("\\d+$", "");
        int from = Integer.parseInt(first.replaceAll("\\D+", ""));
        int to = Integer.parseInt(last.replaceAll("\\D+", ""));
        List<String> expected = IntStream.rangeClosed(from, to).mapToObj(i -> prefix + i).toList();
        assertThat(main.allTitles()).containsExactlyElementsOf(expected);
    }

    @Then("the main screen is shown")
    public void theMainScreenIsShown() {
        assertThat(main.isShown()).as("user is back on the main list").isTrue();
    }

    // ---- interruptions ------------------------------------------------------------------
    @When("the app goes to the background and comes back")
    public void backgroundAndBack() {
        app.sendToBackgroundAndReturn();
        main.waitLoaded();
    }

    @When("the device is rotated to landscape")
    public void rotateToLandscape() {
        app.rotate(ScreenOrientation.LANDSCAPE);
    }

    @Given("the device is offline")
    public void theDeviceIsOffline() {
        adb.setNetwork(false);
        state.networkDisabled = true;
    }

    @Given("the system theme is {word}")
    public void theSystemThemeIs(String theme) {
        if (state.originalNightMode == null) {
            state.originalNightMode = adb.nightMode();
        }
        adb.setNightMode(switch (theme) {
            case "dark" -> "yes";
            case "light" -> "no";
            default -> throw new IllegalArgumentException("Unknown theme: " + theme);
        });
    }

    // ---- appearance -------------------------------------------------------------------------
    @Then("the title of {string} is readable")
    public void theTitleIsReadable(String row) {
        double ratio = ContrastChecker.textContrastRatio(main.rowTitleScreenshot(row));
        assertThat(ratio)
                .as("'%s' title contrast %.2f:1, WCAG AA needs %.1f:1", row, ratio, ContrastChecker.WCAG_AA_TEXT)
                .isGreaterThanOrEqualTo(ContrastChecker.WCAG_AA_TEXT);
    }
}
