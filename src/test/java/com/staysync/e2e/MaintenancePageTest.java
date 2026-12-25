package com.staysync.e2e;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.MaintenanceTicketRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaintenancePageTest extends BaseE2ETest {

    @Autowired
    private MaintenanceTicketRepository maintenanceTicketRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private RoomRepository roomRepository;

    @BeforeEach
    void cleanDb() {
        maintenanceTicketRepository.deleteAll();
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
    }

    @Test
    void shouldCreateAndResolveMaintenanceTicket() {
        Room room = roomRepository.save(
                new Room("703", RoomType.STANDARD, new BigDecimal("1200.00"), 2, RoomStatus.AVAILABLE, 7, "Standart")
        );

        visit("/maintenance");

        selectByValue(By.cssSelector("[data-testid='select-ticket-room']"), String.valueOf(room.getId()));
        type(By.cssSelector("[data-testid='input-ticket-title']"), "Musluk Sızıntısı");
        selectByValue(By.cssSelector("[data-testid='select-ticket-priority']"), "HIGH");
        type(By.cssSelector("[data-testid='input-ticket-description']"), "Banyo lavabosu damlatıyor");
        click(By.cssSelector("[data-testid='btn-create-ticket']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='maintenance-table']"), "Musluk Sızıntısı"
        ));

        long ticketId = maintenanceTicketRepository.findAll().get(0).getId();
        assertEquals("OPEN", waitForVisible(By.cssSelector("[data-testid='ticket-status-" + ticketId + "']")).getText().trim());

        click(By.cssSelector("[data-testid='btn-resolve-ticket-" + ticketId + "']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='ticket-status-" + ticketId + "']"), "RESOLVED"
        ));
        assertEquals("RESOLVED", maintenanceTicketRepository.findById(ticketId).orElseThrow().getStatus());
    }
}
