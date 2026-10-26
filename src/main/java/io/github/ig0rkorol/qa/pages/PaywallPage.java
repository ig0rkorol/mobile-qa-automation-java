package io.github.ig0rkorol.qa.pages;

import java.time.Duration;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.driver.DriverManager;

@Component
public class PaywallPage extends BasePage {

    /** Paywall buttons by the name used in feature files. */
    public enum Button {
        SUBSCRIBE("paywall_btn_subscribe", "Test paywall: subscribe (no-op)"),
        PURCHASE("paywall_btn_purchase", "Test paywall: purchase (no-op)"),
        RESTORE_PURCHASES("paywall_btn_restore", "Test paywall: restore (no-op)"),
        NOT_NOW("paywall_btn_not_now", null);

        final String resourceId;
        /** Toast shown by the billing-disabled test build; null when the button just closes. */
        public final String toast;

        Button(String resourceId, String toast) {
            this.resourceId = resourceId;
            this.toast = toast;
        }

        public static Button fromLabel(String label) {
            return valueOf(label.strip().toUpperCase().replace(' ', '_'));
        }
    }

    private final By title = id("paywall_title");
    private final By message = id("paywall_message");

    public PaywallPage(DriverManager drivers, Settings settings) {
        super(drivers, settings);
    }

    public PaywallPage waitShown() {
        find(title);
        return this;
    }

    public boolean isShown() {
        return isPresent(title);
    }

    public boolean isShown(Duration timeout) {
        return isPresent(title, timeout);
    }

    public void waitClosed() {
        waitClosed(settings.uiTimeout());
    }

    public void waitClosed(Duration timeout) {
        waitGone(title, timeout);
    }

    public String title() {
        return find(title).getText();
    }

    public String message() {
        return find(message).getText();
    }

    public WebElement button(Button button) {
        return find(id(button.resourceId));
    }

    public boolean isOnScreen(Button button) {
        return isPresent(id(button.resourceId));
    }

    public void tap(Button button) {
        button(button).click();
    }

    /** Taps the dimmed area above the dialog. */
    public void tapOutside() {
        int dialogTop = find(title).getRect().getY();
        Dimension size = driver().manage().window().getSize();
        driver().executeScript("mobile: clickGesture",
                Map.of("x", size.getWidth() / 2, "y", Math.max(dialogTop / 3, 10)));
    }

    /** Not clipped: present and about as tall as the primary button. */
    public boolean isFullyVisible(Button button) {
        if (!isOnScreen(button)) {
            return false;
        }
        int reference = button(Button.SUBSCRIBE).getRect().getHeight();
        return button(button).getRect().getHeight() >= reference * 0.9;
    }
}
