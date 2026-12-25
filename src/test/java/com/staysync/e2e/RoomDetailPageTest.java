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
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomDetailPageTest extends BaseE2ETest {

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
    void shouldDisplayRoomDetailsAndReservationHistory() {
        Room room = roomRepository.save(
                new Room("305", RoomType.SUITE, new BigDecimal("3500.00"), 4, RoomStatus.AVAILABLE, 3, "Panoramik süit")
        );
        var reservation = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Zeynep Kaya",
                "zeynep@example.com",
                "05551112233",
                2,
                LocalDate.now().plusDays(2),
                LocalDate.now().plusDays(5),
                true,
                "Balayı"
        ));

        visit("/rooms/" + room.getId());

        assertEquals("305", waitForVisible(By.cssSelector("[data-testid='detail-room-number']")).getText().trim());
        assertEquals("SUITE", waitForVisible(By.cssSelector("[data-testid='detail-room-type']")).getText().trim());
        assertEquals("AVAILABLE", waitForVisible(By.cssSelector("[data-testid='room-detail-status']")).getText().trim());

        By resRow = By.cssSelector("[data-testid='room-res-row-" + reservation.getReservationCode() + "']");
        assertTrue(waitForVisible(resRow).getText().contains("Zeynep Kaya"));
    }
}
