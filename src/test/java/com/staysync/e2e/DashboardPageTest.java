package com.staysync.e2e;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardPageTest extends BaseE2ETest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @BeforeEach
    void cleanAndSeed() {
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        roomRepository.save(new Room("101", RoomType.STANDARD, new BigDecimal("1500.00"), 2, RoomStatus.AVAILABLE, 1, "Standart"));
    }

    @Test
    void shouldLoadSummaryCardsAndNavigateQuickLinks() {
        visit("/dashboard");

        assertTrue(waitForVisible(By.cssSelector("[data-testid='kpi-occupancy-rate']")).isDisplayed());
        assertTrue(waitForVisible(By.cssSelector("[data-testid='kpi-available-rooms']")).isDisplayed());
        assertTrue(waitForVisible(By.cssSelector("[data-testid='kpi-today-arrivals']")).isDisplayed());
        assertTrue(waitForVisible(By.cssSelector("[data-testid='kpi-today-departures']")).isDisplayed());
        assertEquals("1", waitForVisible(By.cssSelector("[data-testid='metric-available-rooms']")).getText().trim());

        click(By.cssSelector("[data-testid='quick-action-add-room']"));
        wait.until(ExpectedConditions.urlContains("/rooms"));
        assertTrue(driver.getCurrentUrl().endsWith("/rooms"));

        visit("/dashboard");
        click(By.cssSelector("[data-testid='quick-action-add-guest']"));
        wait.until(ExpectedConditions.urlContains("/guests"));
        assertTrue(driver.getCurrentUrl().endsWith("/guests"));

        visit("/dashboard");
        click(By.cssSelector("[data-testid='quick-action-front-desk']"));
        wait.until(ExpectedConditions.urlContains("/front-desk"));
        assertTrue(driver.getCurrentUrl().endsWith("/front-desk"));

        visit("/dashboard");
        click(By.cssSelector("[data-testid='quick-action-new-reservation']"));
        wait.until(ExpectedConditions.urlContains("/reservations/new"));
        assertTrue(driver.getCurrentUrl().endsWith("/reservations/new"));
    }
}
