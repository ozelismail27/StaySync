package com.staysync.e2e;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.ReservationDtos;
import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.InvoiceRepository;
import com.staysync.repository.PaymentRepository;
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

class InvoicesPageTest extends BaseE2ETest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private GuestRepository guestRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ReservationService reservationService;

    @BeforeEach
    void cleanDb() {
        paymentRepository.deleteAll();
        invoiceRepository.deleteAll();
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        guestRepository.deleteAll();
    }

    @Test
    void shouldIssueInvoiceAndShowInList() {
        Room room = roomRepository.save(
                new Room("701", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 7, "Standart")
        );
        var reservation = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Emre Yılmaz",
                "emre@example.com",
                "05551112233",
                2,
                LocalDate.now().plusDays(2),
                LocalDate.now().plusDays(4),
                true,
                null
        ));

        visit("/invoices");

        selectByValue(By.cssSelector("[data-testid='select-invoice-reservation']"), String.valueOf(reservation.getId()));
        click(By.cssSelector("[data-testid='btn-create-invoice']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='invoices-table']"), reservation.getReservationCode()
        ));
        String tableText = waitForVisible(By.cssSelector("[data-testid='invoices-table']")).getText();
        assertTrue(tableText.contains("ISSUED"));
        assertTrue(tableText.contains("2000.00"));
    }
}
