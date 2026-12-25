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

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportsPageTest extends BaseE2ETest {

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
    void shouldApplyDateFilterAndDisplayMetricsAndTables() {
        Room room = roomRepository.save(
                new Room("501", RoomType.SUITE, new BigDecimal("2000.00"), 3, RoomStatus.AVAILABLE, 5, "Süit")
        );
        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = start.plusDays(2);

        reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Selin Koç",
                "selin@example.com",
                "05327778899",
                2,
                start,
                end,
                true,
                null
        ));

        visit("/reports");

        setDateInput(By.cssSelector("[data-testid='input-report-start-date']"), start.toString());
        setDateInput(By.cssSelector("[data-testid='input-report-end-date']"), end.minusDays(1).toString());
        click(By.cssSelector("[data-testid='btn-generate-report']"));

        wait.until(ExpectedConditions.urlContains("startDate=" + start));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='report-total-revenue']"), "4000.00"
        ));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='report-occupancy-rate']")).getText().contains("100.0%"));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='report-roomtype-table']")).isDisplayed());
        assertTrue(waitForVisible(By.cssSelector("[data-testid='report-daily-table']")).isDisplayed());
    }
}
