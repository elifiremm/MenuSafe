package com.menusafe.menusafe.e2e;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

import static org.openqa.selenium.support.ui.ExpectedConditions.*;

final class AdminPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    AdminPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(visibilityOfElementLocated(By.cssSelector("#rows tr")));
    }

    LoginPage logout() {
        driver.findElement(By.id("logout")).click();
        return new LoginPage(driver);
    }

    List<String> names() {
        wait.until(elementToBeClickable(By.id("add")));
        return driver.findElements(By.cssSelector("#rows td:first-child")).stream()
                .map(WebElement::getText).toList();
    }

    void startAdding() {
        wait.until(elementToBeClickable(By.id("add"))).click();
        wait.until(visibilityOfElementLocated(By.id("meal-form")));
    }

    void fillDrink(String name, String price) {
        driver.findElement(By.id("name")).sendKeys(name);
        driver.findElement(By.id("ingredients")).sendKeys("Limon, su");
        driver.findElement(By.id("price")).sendKeys(price);
        new Select(driver.findElement(By.id("category"))).selectByValue("BEVERAGE");
        new Select(driver.findElement(By.id("dietType"))).selectByValue("VEGAN");
        new Select(driver.findElement(By.id("allergensKnown"))).selectByValue("true");
    }

    void rename(long id, String newName) {
        wait.until(elementToBeClickable(By.id("edit-" + id))).click();
        WebElement name = wait.until(visibilityOfElementLocated(By.id("name")));
        name.clear();
        name.sendKeys(newName);
        save();
    }

    void save() {
        wait.until(elementToBeClickable(By.id("save"))).click();
    }

    String askToDelete(long id) {
        wait.until(elementToBeClickable(By.id("delete-" + id))).click();
        return wait.until(visibilityOfElementLocated(By.id("question"))).getText();
    }

    void confirmDelete() {
        wait.until(elementToBeClickable(By.id("confirm-delete"))).click();
    }

    String feedback() {
        return wait.until(visibilityOfElementLocated(By.id("feedback"))).getText();
    }

    String validationError() {
        return wait.until(visibilityOfElementLocated(By.id("form-error"))).getText();
    }

    MenuPage openMenu() {
        driver.findElement(By.id("menu-link")).click();
        return new MenuPage(driver);
    }
}
