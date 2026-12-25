package com.staysync.e2e;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.ReservationDtos;
import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import com.staysync.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationsPageTest extends BaseE2ETest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private GuestRepository guestRepository;

    @Autowired
    private ReservationService reservationService;

    @BeforeEach
    void cleanDb() {
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        guestRepository.deleteAll();
    }

    @Test
    void shouldListFilterAndCancelReservation() {
        Room room = roomRepository.save(
                new Room("401", RoomType.STANDARD, new BigDecimal("1500.00"), 2, RoomStatus.AVAILABLE, 4, "Standart")
        );

        var confirmed = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Caner Aydın",
                "caner@example.com",
                "05331234567",
                2,
                LocalDate.now().plusDays(3),
                LocalDate.now().plusDays(5),
                true,
                null
        ));

        var pending = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Merve Şahin",
                "merve@example.com",
                "05339876543",
                1,
                LocalDate.now().plusDays(7),
                LocalDate.now().plusDays(9),
                false,
                null
        ));

        visit("/reservations");

        assertTrue(waitForVisible(By.cssSelector("[data-testid='res-row-" + confirmed.getReservationCode() + "']")).isDisplayed());
        assertTrue(waitForVisible(By.cssSelector("[data-testid='res-row-" + pending.getReservationCode() + "']")).isDisplayed());

        selectByValue(By.cssSelector("[data-testid='select-res-status']"), "CONFIRMED");
        click(By.cssSelector("[data-testid='btn-filter-reservations']"));

        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.cssSelector("[data-testid='res-row-" + pending.getReservationCode() + "']")
        ));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='res-row-" + confirmed.getReservationCode() + "']")).isDisplayed());

        click(By.cssSelector("[data-testid='btn-cancel-res-" + confirmed.getId() + "']"));

        wait.until(ExpectedConditions.urlContains("/reservations"));
        selectByValue(By.cssSelector("[data-testid='select-res-status']"), "");
        click(By.cssSelector("[data-testid='btn-filter-reservations']"));

        String statusText = waitForVisible(
                By.cssSelector("[data-testid='res-status-" + confirmed.getReservationCode() + "']")
        ).getText().trim();
        assertEquals("CANCELLED", statusText);
    }
}
