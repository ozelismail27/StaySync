package com.staysync.service;

import com.staysync.domain.entity.Invoice;
import com.staysync.domain.entity.Payment;
import com.staysync.domain.entity.Reservation;
import com.staysync.exception.ResourceNotFoundException;
import com.staysync.repository.InvoiceRepository;
import com.staysync.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class InvoicePaymentService {

    private static final BigDecimal DEFAULT_TAX_RATE = new BigDecimal("0.10");

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ReservationService reservationService;

    public InvoicePaymentService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            ReservationService reservationService
    ) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.reservationService = reservationService;
    }

    @Transactional
    public Invoice issueInvoice(Long reservationId) {
        Reservation reservation = reservationService.findById(reservationId);
        BigDecimal total = reservation.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = total.multiply(DEFAULT_TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.subtract(tax).setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        invoice.setReservation(reservation);
        invoice.setSubtotal(subtotal);
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(total);
        invoice.setStatus("ISSUED");
        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Payment recordPayment(Long invoiceId, BigDecimal amount, String paymentMethod, String referenceCode) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura bulunamadı: " + invoiceId));

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        payment.setPaymentMethod(paymentMethod);
        payment.setReferenceCode(referenceCode);
        Payment saved = paymentRepository.save(payment);

        BigDecimal totalPaid = paymentRepository.findByInvoiceId(invoiceId).stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalPaid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus("PAID");
            invoiceRepository.save(invoice);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Invoice> findAllInvoices() {
        return invoiceRepository.findAllByOrderByIssuedAtDesc();
    }
}
