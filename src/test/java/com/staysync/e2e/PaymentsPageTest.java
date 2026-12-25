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
import com.staysync.service.InvoicePaymentService;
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

class PaymentsPageTest extends BaseE2ETest {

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

    @Autowired
    private InvoicePaymentService invoicePaymentService;

    @BeforeEach
    void cleanDb() {
        paymentRepository.deleteAll();
        invoiceRepository.deleteAll();
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        guestRepository.deleteAll();
    }

    @Test
    void shouldRecordPaymentAndVerifyInvoicePaid() {
        Room room = roomRepository.save(
                new Room("702", RoomType.DELUXE, new BigDecimal("1500.00"), 2, RoomStatus.AVAILABLE, 7, "Deluxe")
        );
        var reservation = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                room.getId(),
                "Seda Demir",
                "seda@example.com",
                "05559998877",
                2,
                LocalDate.now().plusDays(3),
                LocalDate.now().plusDays(5),
                true,
                null
        ));
        var invoice = invoicePaymentService.issueInvoice(reservation.getId());

        visit("/payments");

        selectByValue(By.cssSelector("[data-testid='select-payment-invoice']"), String.valueOf(invoice.getId()));
        type(By.cssSelector("[data-testid='input-payment-amount']"), invoice.getTotalAmount().toString());
        selectByValue(By.cssSelector("[data-testid='select-payment-method']"), "CREDIT_CARD");
        type(By.cssSelector("[data-testid='input-payment-reference']"), "POS-E2E-01");
        click(By.cssSelector("[data-testid='btn-record-payment']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='payments-table']"), "POS-E2E-01"
        ));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='payments-table']")).getText().contains(invoice.getInvoiceNumber()));
        assertEquals("PAID", invoiceRepository.findById(invoice.getId()).orElseThrow().getStatus());
    }
}
