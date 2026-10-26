package io.github.ig0rkorol.qa.pages;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebElement;
import org.springframework.stereotype.Component;

import io.appium.java_client.AppiumBy;
import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.driver.DriverManager;

@Component
public class MainPage extends BasePage {

    private static final String LIST_SELECTOR = "new UiScrollable(new UiSelector().resourceIdMatches(\".*:id/list_rv\"))";

    private final By list = id("list_rv");
    private final By rowTitle = id("my_adapter_item_tv");
    private final By download = id("my_adapter_item_btn");
    private final String rowTitleId;
    private final String downloadId;

    public MainPage(DriverManager drivers, Settings settings) {
        super(drivers, settings);
        this.rowTitleId = settings.appPackage() + ":id/my_adapter_item_tv";
        this.downloadId = settings.appPackage() + ":id/my_adapter_item_btn";
    }

    public MainPage waitLoaded(Duration timeout) {
        find(list, timeout);
        find(download, timeout);
        return this;
    }

    public MainPage waitLoaded() {
        return waitLoaded(settings.uiTimeout());
    }

    public boolean isShown() {
        return isPresent(list);
    }

    public List<String> visibleTitles() {
        return findAll(rowTitle).stream().map(WebElement::getText).toList();
    }

    /** Scrolls through the whole list and collects every row title. */
    public List<String> allTitles() {
        List<String> seen = new ArrayList<>();
        while (true) {
            List<String> fresh = visibleTitles().stream().filter(t -> !seen.contains(t)).toList();
            if (fresh.isEmpty()) {
                return seen;
            }
            seen.addAll(fresh);
            driver().findElement(AppiumBy.androidUIAutomator(LIST_SELECTOR + ".scrollForward()"));
        }
    }

    /** DOWNLOAD button in the row with the given title; scrolls the list to it. */
    private WebElement downloadButton(String title) {
        driver().findElement(AppiumBy.androidUIAutomator(
                LIST_SELECTOR + ".scrollIntoView(new UiSelector().text(\"" + title + "\"))"));
        return find(AppiumBy.xpath(titleXpath(title) + "/following-sibling::*[@resource-id='" + downloadId + "']"));
    }

    public void tapDownload(String title) {
        downloadButton(title).click();
    }

    public void doubleTapDownload(String title) {
        String elementId = ((RemoteWebElement) downloadButton(title)).getId();
        driver().executeScript("mobile: doubleClickGesture", Map.of("elementId", elementId));
    }

    /** Screenshot of just the row title element (for contrast checks). */
    public byte[] rowTitleScreenshot(String title) {
        return find(AppiumBy.xpath(titleXpath(title))).getScreenshotAs(OutputType.BYTES);
    }

    private String titleXpath(String title) {
        return "//*[@resource-id='" + rowTitleId + "' and @text='" + title + "']";
    }
}
