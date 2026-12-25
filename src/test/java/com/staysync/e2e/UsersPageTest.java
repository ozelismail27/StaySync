package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UsersPageTest extends BaseE2ETest {

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void cleanCreatedUser() {
        userRepository.findByUsernameIgnoreCase("e2e_staff").ifPresent(userRepository::delete);
    }

    @Test
    void shouldListSeedUsersAndCreateNewUserAsAdmin() {
        visit("/users");

        assertTrue(waitForVisible(By.cssSelector("[data-testid='user-row-admin']")).isDisplayed());

        type(By.cssSelector("[data-testid='input-user-username']"), "e2e_staff");
        type(By.cssSelector("[data-testid='input-user-password']"), "pass123");
        type(By.cssSelector("[data-testid='input-user-fullname']"), "E2E Personel");
        type(By.cssSelector("[data-testid='input-user-email']"), "e2e.staff@staysync.local");
        selectByValue(By.cssSelector("[data-testid='select-user-role']"), "RECEPTIONIST");
        click(By.cssSelector("[data-testid='btn-create-user']"));

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[data-testid='user-row-e2e_staff']")));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='users-table']")).getText().contains("E2E Personel"));
    }
}
