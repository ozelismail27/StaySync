package com.staysync.repository;

import com.staysync.domain.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    Optional<Guest> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Guest> findAllByOrderByFullNameAsc();

    @Query("""
            SELECT g FROM Guest g
            WHERE LOWER(g.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(g.email) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(g.phone, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(g.identityNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
            ORDER BY g.fullName ASC
            """)
    List<Guest> searchGuests(@Param("query") String query);
}
