package com.staysync.repository;

import com.staysync.domain.entity.MaintenanceTicket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, Long> {
    List<MaintenanceTicket> findByStatusOrderByCreatedAtDesc(String status);

    @EntityGraph(attributePaths = {"room"})
    List<MaintenanceTicket> findAllByOrderByCreatedAtDesc();
}
