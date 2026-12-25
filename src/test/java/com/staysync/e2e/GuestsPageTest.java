package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuestsPageTest extends BaseE2ETest {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private GuestRepository guestRepository;

    @BeforeEach
    void cleanDb() {
        reservationRepository.deleteAll();
        guestRepository.deleteAll();
    }

    @Test
    void shouldCreateGuestAndFindViaSearch() {
        visit("/guests");

        type(By.cssSelector("[data-testid='input-guest-fullname']"), "Ahmet Yılmaz");
        type(By.cssSelector("[data-testid='input-guest-email']"), "ahmet.yilmaz@example.com");
        type(By.cssSelector("[data-testid='input-guest-phone']"), "05321112233");
        click(By.cssSelector("[data-testid='btn-save-guest']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='guests-table']"), "Ahmet Yılmaz"
        ));

        type(By.cssSelector("[data-testid='input-guest-fullname']"), "Elif Demir");
        type(By.cssSelector("[data-testid='input-guest-email']"), "elif.demir@example.com");
        type(By.cssSelector("[data-testid='input-guest-phone']"), "05442223344");
        click(By.cssSelector("[data-testid='btn-save-guest']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='guests-table']"), "Elif Demir"
        ));

        type(By.cssSelector("[data-testid='input-guest-search']"), "Ahmet");
        click(By.cssSelector("[data-testid='btn-search-guests']"));

        wait.until(ExpectedConditions.urlContains("query=Ahmet"));
        String tableText = waitForVisible(By.cssSelector("[data-testid='guests-table']")).getText();
        assertTrue(tableText.contains("Ahmet Yılmaz"));
        assertFalse(tableText.contains("Elif Demir"));
    }
}
