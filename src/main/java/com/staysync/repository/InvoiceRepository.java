package com.staysync.repository;

import com.staysync.domain.entity.Invoice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    List<Invoice> findByReservationId(Long reservationId);

    @EntityGraph(attributePaths = {"reservation"})
    List<Invoice> findAllByOrderByIssuedAtDesc();
}
