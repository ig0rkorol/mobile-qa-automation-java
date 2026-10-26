package io.github.ig0rkorol.qa.pages;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.driver.DriverManager;

/** Explicit-wait helpers shared by all page objects. No implicit waits, no sleeps. */
public abstract class BasePage {

    protected final DriverManager drivers;
    protected final Settings settings;

    protected BasePage(DriverManager drivers, Settings settings) {
        this.drivers = drivers;
        this.settings = settings;
    }

    protected AndroidDriver driver() {
        return drivers.driver();
    }

    /** Locator for an app resource-id. */
    protected By id(String name) {
        return AppiumBy.id(settings.appPackage() + ":id/" + name);
    }

    protected WebDriverWait waitFor(Duration timeout) {
        WebDriverWait wait = new WebDriverWait(driver(), timeout);
        wait.pollingEvery(Duration.ofMillis(250));
        return wait;
    }

    protected WebElement find(By locator) {
        return find(locator, settings.uiTimeout());
    }

    protected WebElement find(By locator, Duration timeout) {
        return waitFor(timeout)
                .withMessage("Element " + locator + " not found")
                .until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    protected List<WebElement> findAll(By locator) {
        return driver().findElements(locator);
    }

    protected boolean isPresent(By locator) {
        return !driver().findElements(locator).isEmpty();
    }

    protected boolean isPresent(By locator, Duration timeout) {
        try {
            find(locator, timeout);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected void waitGone(By locator, Duration timeout) {
        waitFor(timeout)
                .withMessage("Element " + locator + " is still shown")
                .until(d -> d.findElements(locator).isEmpty());
    }

    /** UiAutomator2 exposes toasts as android.widget.Toast for a few seconds. */
    public String waitToast(String text) {
        return find(AppiumBy.xpath("//android.widget.Toast[@text='" + text + "']"), Duration.ofSeconds(5)).getText();
    }

    public void back() {
        driver().navigate().back();
    }

    public String currentActivity() {
        return driver().currentActivity();
    }
}
