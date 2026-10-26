package io.github.ig0rkorol.qa.pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.springframework.stereotype.Component;

import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.driver.DriverManager;

@Component
public class SplashPage extends BasePage {

    private final By appName = id("splash_app_name");

    public SplashPage(DriverManager drivers, Settings settings) {
        super(drivers, settings);
    }

    public boolean isShown(Duration timeout) {
        return isPresent(appName, timeout);
    }

    public boolean isShown() {
        return isPresent(appName);
    }

    public String title() {
        return find(appName).getText();
    }
}
