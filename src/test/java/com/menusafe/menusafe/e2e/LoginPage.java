package com.menusafe.menusafe.e2e;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

final class LoginPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    LoginPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(visibilityOfElementLocated(By.id("login-form")));
    }

    void submit(String username, String password) {
        driver.findElement(By.id("username")).sendKeys(username);
        driver.findElement(By.id("password")).sendKeys(password);
        driver.findElement(By.id("login-submit")).click();
    }

    String error() {
        return wait.until(visibilityOfElementLocated(By.id("login-error"))).getText();
    }

    String logoutMessage() {
        return wait.until(visibilityOfElementLocated(By.id("logout-message"))).getText();
    }
}
