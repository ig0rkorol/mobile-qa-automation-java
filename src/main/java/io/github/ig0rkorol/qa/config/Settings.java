package io.github.ig0rkorol.qa.config;

import java.nio.file.Path;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Typed access to framework.properties (each value overridable by env var). */
@Component
public class Settings {

    @Value("${app.path}") private String appPath;
    @Value("${app.package}") private String appPackage;
    @Value("${app.launch-activity}") private String launchActivity;
    @Value("${app.main-activity}") private String mainActivity;
    @Value("${device.serial}") private String deviceSerial;
    @Value("${appium.url}") private String appiumUrl;
    @Value("${appium.port}") private int appiumPort;
    @Value("${timeout.scale}") private double timeoutScale;
    @Value("${timeout.splash}") private long splashTimeoutSec;
    @Value("${timeout.ui}") private long uiTimeoutSec;
    @Value("${artifacts.dir}") private String artifactsDir;
    @Value("${ai.enabled}") private String aiEnabled;
    @Value("${ai.model}") private String aiModel;

    public Path appPath() { return Path.of(appPath).toAbsolutePath(); }
    public String appPackage() { return appPackage; }
    public String launchActivity() { return launchActivity; }
    public String mainActivity() { return mainActivity; }
    public String deviceSerial() { return deviceSerial; }
    public String appiumUrl() { return appiumUrl; }
    public int appiumPort() { return appiumPort; }
    public Duration splashTimeout() { return scaled(splashTimeoutSec); }
    public Duration uiTimeout() { return scaled(uiTimeoutSec); }
    public Path artifactsDir() { return Path.of(artifactsDir).toAbsolutePath(); }
    public boolean aiEnabled() { return !"0".equals(aiEnabled); }
    public String aiModel() { return aiModel; }

    public Duration scaled(long seconds) {
        return Duration.ofMillis((long) (seconds * 1000 * timeoutScale));
    }
}
