package com.staysync.e2e;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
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

class FrontDeskPageTest extends BaseE2ETest {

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
    void shouldCheckInAndThenCheckOutGuest() {
        Room room = roomRepository.save(
                new Room("205", RoomType.DELUXE, new BigDecimal("2200.00"), 2, RoomStatus.AVAILABLE, 2, "Deluxe")
        );
        var reservation = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Burak Yıldız",
                "burak@example.com",
                "05559991122",
                2,
                LocalDate.now(),
                LocalDate.now().plusDays(2),
                true,
                null
        ));

        visit("/front-desk");

        By checkInRow = By.cssSelector("[data-testid='checkin-row-" + reservation.getReservationCode() + "']");
        assertTrue(waitForVisible(checkInRow).isDisplayed());

        click(By.cssSelector("[data-testid='btn-checkin-" + reservation.getId() + "']"));

        By checkOutRow = By.cssSelector("[data-testid='checkout-row-" + reservation.getReservationCode() + "']");
        assertTrue(waitForVisible(checkOutRow).isDisplayed());
        assertEquals(RoomStatus.OCCUPIED, roomRepository.findById(room.getId()).orElseThrow().getStatus());

        click(By.cssSelector("[data-testid='btn-checkout-cleaning-" + reservation.getId() + "']"));

        wait.until(ExpectedConditions.invisibilityOfElementLocated(checkOutRow));
        assertEquals(ReservationStatus.CHECKED_OUT, reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
        assertEquals(RoomStatus.OUT_OF_CHECKOUT, roomRepository.findById(room.getId()).orElseThrow().getStatus());
    }
}
