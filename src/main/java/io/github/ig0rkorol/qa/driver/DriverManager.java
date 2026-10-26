package io.github.ig0rkorol.qa.driver;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.Duration;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.service.local.AppiumDriverLocalService;
import io.appium.java_client.service.local.AppiumServiceBuilder;
import io.appium.java_client.service.local.flags.GeneralServerFlag;
import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.device.Adb;

/**
 * One Appium session for the whole run (created lazily, closed when the Spring context
 * shuts down). Per-scenario isolation is done by cold-starting the app, not the session.
 */
@Component
public class DriverManager implements DisposableBean {

    private final Settings settings;
    private final Adb adb;
    private AppiumDriverLocalService service;
    private AndroidDriver driver;

    public DriverManager(Settings settings, Adb adb) {
        this.settings = settings;
        this.adb = adb;
    }

    public synchronized AndroidDriver driver() {
        if (driver == null) {
            driver = new AndroidDriver(serverUrl(), options());
        }
        return driver;
    }

    public boolean isStarted() {
        return driver != null;
    }

    private UiAutomator2Options options() {
        UiAutomator2Options options = new UiAutomator2Options()
                .setUdid(adb.serial())
                .setApp(settings.appPath().toString())
                .setAppPackage(settings.appPackage())
                .setAppActivity(settings.launchActivity())
                // Splash hands over to MainActivity — don't block on the launch activity.
                .setAppWaitActivity("*")
                .setAutoGrantPermissions(true)
                .setNoReset(true) // state is reset explicitly per scenario
                .setNewCommandTimeout(Duration.ofMinutes(5));
        options.setCapability("appium:disableWindowAnimation", true);
        options.setCapability("appium:uiautomator2ServerInstallTimeout", 120_000);
        options.setCapability("appium:adbExecTimeout", 60_000);
        return options;
    }

    private URL serverUrl() {
        try {
            if (!settings.appiumUrl().isBlank()) {
                return URI.create(settings.appiumUrl()).toURL();
            }
            service = new AppiumServiceBuilder()
                    .usingPort(settings.appiumPort())
                    .withArgument(GeneralServerFlag.LOG_LEVEL, "warn")
                    .withTimeout(Duration.ofSeconds(60))
                    .build();
            service.start();
            return service.getUrl();
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Bad Appium URL", e);
        }
    }

    @Override
    public synchronized void destroy() {
        try {
            if (driver != null) {
                driver.quit();
            }
        } finally {
            driver = null;
            if (service != null && service.isRunning()) {
                service.stop();
            }
        }
    }
}
