package com.staysync.repository;

import com.staysync.domain.entity.Payment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceId(Long invoiceId);

    @EntityGraph(attributePaths = {"invoice"})
    List<Payment> findAllByOrderByPaidAtDesc();
}
