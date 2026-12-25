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

class HousekeepingPageTest extends BaseE2ETest {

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
    void shouldTransitionCleaningAndMaintenanceRoomsToAvailable() {
        Room cleaningRoom = roomRepository.save(
                new Room("301", RoomType.STANDARD, new BigDecimal("1400.00"), 2, RoomStatus.OUT_OF_CHECKOUT, 3, "Temizlikte")
        );
        Room maintenanceRoom = roomRepository.save(
                new Room("302", RoomType.STANDARD, new BigDecimal("1400.00"), 2, RoomStatus.MAINTENANCE, 3, "Bakımda")
        );

        visit("/housekeeping");

        click(By.cssSelector("[data-testid='btn-hk-complete-301']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='hk-status-301']"), "AVAILABLE"
        ));
        assertEquals(RoomStatus.AVAILABLE, roomRepository.findById(cleaningRoom.getId()).orElseThrow().getStatus());

        selectByValue(By.cssSelector("[data-testid='select-hk-status-302']"), "AVAILABLE");
        click(By.cssSelector("[data-testid='btn-hk-save-302']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='hk-status-302']"), "AVAILABLE"
        ));
        assertEquals(RoomStatus.AVAILABLE, roomRepository.findById(maintenanceRoom.getId()).orElseThrow().getStatus());
    }
}
