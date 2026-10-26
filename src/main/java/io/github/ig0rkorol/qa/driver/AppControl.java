package io.github.ig0rkorol.qa.driver;

import java.time.Duration;

import org.openqa.selenium.ScreenOrientation;
import org.springframework.stereotype.Component;

import io.appium.java_client.appmanagement.ApplicationState;
import io.github.ig0rkorol.qa.config.Settings;

/** App-level lifecycle actions: cold start, background/foreground, rotation. */
@Component
public class AppControl {

    private final DriverManager drivers;
    private final Settings settings;

    public AppControl(DriverManager drivers, Settings settings) {
        this.drivers = drivers;
        this.settings = settings;
    }

    /** Fresh process every time — scenarios stay independent and order-free. */
    public void coldStart() {
        drivers.driver().terminateApp(settings.appPackage());
        drivers.driver().activateApp(settings.appPackage());
    }

    public void sendToBackgroundAndReturn() {
        drivers.driver().runAppInBackground(Duration.ofSeconds(-1)); // stays in background until activated
        drivers.driver().activateApp(settings.appPackage());
    }

    public boolean isInForeground() {
        return drivers.driver().queryAppState(settings.appPackage()) == ApplicationState.RUNNING_IN_FOREGROUND;
    }

    public void rotate(ScreenOrientation orientation) {
        drivers.driver().rotate(orientation);
    }

    public void resetOrientation() {
        if (drivers.isStarted() && drivers.driver().getOrientation() != ScreenOrientation.PORTRAIT) {
            drivers.driver().rotate(ScreenOrientation.PORTRAIT);
        }
    }

    public String currentActivity() {
        return drivers.driver().currentActivity();
    }
}
