package com.menusafe.menusafe.e2e;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

import static org.openqa.selenium.support.ui.ExpectedConditions.*;

final class MenuPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    MenuPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(visibilityOfElementLocated(By.id("count")));
    }

    List<String> names() {
        wait.until(textMatches(By.id("count"), java.util.regex.Pattern.compile("\\d+ yemek")));
        return driver.findElements(By.cssSelector("#meals h3 button")).stream()
                .map(WebElement::getText).toList();
    }

    String count() {
        return driver.findElement(By.id("count")).getText();
    }

    void search(String text) {
        driver.findElement(By.id("search")).sendKeys(text);
    }

    void selectCategory(String category) {
        wait.until(elementToBeClickable(By.cssSelector("#categories label:has(#category-" + category + ")"))).click();
    }

    void selectDiet(String diet) {
        wait.until(elementToBeClickable(By.id("dietType-" + diet))).click();
    }

    void exclude(String allergen) {
        wait.until(elementToBeClickable(By.id("excludeAllergens-" + allergen))).click();
    }

    String openDetails(long id) {
        wait.until(elementToBeClickable(By.id("meal-" + id))).click();
        wait.until(visibilityOfElementLocated(By.id("detail-name")));
        return driver.findElement(By.id("detail")).getText();
    }

    void closeDetails() {
        driver.findElement(By.id("close-detail")).click();
        wait.until(invisibilityOfElementLocated(By.id("detail")));
    }

    String status() {
        return driver.findElement(By.id("status")).getText();
    }

    void reset() {
        driver.findElement(By.id("reset")).click();
    }

    boolean filtersAreClear() {
        return driver.findElement(By.id("search")).getDomProperty("value").isEmpty()
                && driver.findElement(By.id("category-all")).isSelected()
                && driver.findElement(By.id("dietType-all")).isSelected()
                && driver.findElements(By.cssSelector("#exclusions :checked")).isEmpty();
    }
}
