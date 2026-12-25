package com.staysync.e2e;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NewReservationPageTest extends BaseE2ETest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private GuestRepository guestRepository;

    @BeforeEach
    void cleanDb() {
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        guestRepository.deleteAll();
    }

    @Test
    void shouldPreviewDynamicPriceAndCreateReservation() {
        Room room = roomRepository.save(
                new Room("105", RoomType.STANDARD, new BigDecimal("1200.00"), 2, RoomStatus.AVAILABLE, 1, "Standart")
        );

        visit("/reservations/new");

        selectByValue(By.cssSelector("[data-testid='select-res-room']"), String.valueOf(room.getId()));
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);
        setDateInput(By.cssSelector("[data-testid='input-res-checkin']"), checkIn.toString());
        setDateInput(By.cssSelector("[data-testid='input-res-checkout']"), checkOut.toString());

        click(By.cssSelector("[data-testid='btn-preview-price']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='price-preview-box']"), "2400.00"
        ));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='price-preview-box']")).getText().contains("2400.00"));

        type(By.cssSelector("[data-testid='input-res-guest-name']"), "Deniz Arslan");
        type(By.cssSelector("[data-testid='input-res-guest-email']"), "deniz.arslan@example.com");
        type(By.cssSelector("[data-testid='input-res-guest-phone']"), "05554443322");
        click(By.cssSelector("[data-testid='btn-submit-reservation']"));

        wait.until(ExpectedConditions.urlContains("/reservations"));
        assertEquals(1L, reservationRepository.count());
        assertTrue(waitForVisible(By.cssSelector("[data-testid='reservations-table']")).getText().contains("Deniz Arslan"));
    }
}
