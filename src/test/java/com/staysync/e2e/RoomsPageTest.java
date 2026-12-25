package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomsPageTest extends BaseE2ETest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @BeforeEach
    void cleanDb() {
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
    }

    @Test
    void shouldCreateRoomsAndFilterByRoomType() {
        visit("/rooms");

        type(By.cssSelector("[data-testid='input-room-number']"), "203");
        selectByValue(By.cssSelector("[data-testid='select-room-type']"), "DELUXE");
        type(By.cssSelector("[data-testid='input-room-base-price']"), "2400");
        type(By.cssSelector("[data-testid='input-room-capacity']"), "3");
        type(By.cssSelector("[data-testid='input-room-floor']"), "2");
        click(By.cssSelector("[data-testid='btn-create-room']"));

        assertTrue(waitForVisible(By.cssSelector("[data-testid='room-row-203']")).isDisplayed());

        type(By.cssSelector("[data-testid='input-room-number']"), "101");
        selectByValue(By.cssSelector("[data-testid='select-room-type']"), "STANDARD");
        type(By.cssSelector("[data-testid='input-room-base-price']"), "1200");
        type(By.cssSelector("[data-testid='input-room-capacity']"), "2");
        type(By.cssSelector("[data-testid='input-room-floor']"), "1");
        click(By.cssSelector("[data-testid='btn-create-room']"));

        assertTrue(waitForVisible(By.cssSelector("[data-testid='room-row-101']")).isDisplayed());

        selectByValue(By.cssSelector("[data-testid='filter-room-type']"), "DELUXE");
        click(By.cssSelector("[data-testid='btn-filter-rooms']"));

        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector("[data-testid='room-row-101']")));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='room-row-203']")).isDisplayed());
    }
}
