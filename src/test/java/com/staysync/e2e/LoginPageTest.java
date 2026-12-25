package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginPageTest extends BaseE2ETest {

    @Test
    void shouldRejectInvalidLoginAndAllowValidLogin() {
        click(By.cssSelector("[data-testid='btn-logout']"));
        wait.until(ExpectedConditions.urlContains("/login"));

        type(By.cssSelector("[data-testid='input-username']"), "hatali_kullanici");
        type(By.cssSelector("[data-testid='input-password']"), "yanlis_sifre");
        click(By.cssSelector("[data-testid='btn-login']"));

        assertTrue(waitForVisible(By.cssSelector("[data-testid='login-error']")).isDisplayed());

        loginAs("reception", "reception123");
        assertTrue(driver.getCurrentUrl().contains("/dashboard"));
    }
}
