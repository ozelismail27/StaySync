package com.staysync.repository;

import com.staysync.domain.entity.Reservation;
import com.staysync.domain.enums.ReservationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @EntityGraph(attributePaths = {"room", "guest"})
    List<Reservation> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"room", "guest"})
    Optional<Reservation> findWithRoomById(Long id);

    @EntityGraph(attributePaths = {"room", "guest"})
    List<Reservation> findByRoomIdOrderByCheckInDateDesc(Long roomId);

    @EntityGraph(attributePaths = {"room", "guest"})
    List<Reservation> findByStatusInOrderByCheckInDateAsc(Collection<ReservationStatus> statuses);

    @EntityGraph(attributePaths = {"room", "guest"})
    List<Reservation> findByCheckInDateAndStatusInOrderByRoomRoomNumberAsc(LocalDate checkInDate, Collection<ReservationStatus> statuses);

    @EntityGraph(attributePaths = {"room", "guest"})
    List<Reservation> findByCheckOutDateAndStatusOrderByRoomRoomNumberAsc(LocalDate checkOutDate, ReservationStatus status);

    @Query("""
            SELECT COUNT(r) > 0
            FROM Reservation r
            WHERE r.room.id = :roomId
              AND r.status IN :blockingStatuses
              AND r.checkInDate < :checkOutDate
              AND r.checkOutDate > :checkInDate
              AND (:excludeId IS NULL OR r.id <> :excludeId)
            """)
    boolean existsOverlappingReservation(
            @Param("roomId") Long roomId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate,
            @Param("blockingStatuses") Collection<ReservationStatus> blockingStatuses,
            @Param("excludeId") Long excludeId
    );

    @EntityGraph(attributePaths = {"room", "guest"})
    @Query("""
            SELECT r
            FROM Reservation r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:fromDate IS NULL OR r.checkOutDate >= :fromDate)
              AND (:toDate IS NULL OR r.checkInDate <= :toDate)
              AND (:query IS NULL OR :query = ''
                   OR LOWER(r.guestName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(r.guestEmail) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(r.reservationCode) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(r.room.roomNumber) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY r.checkInDate DESC, r.createdAt DESC
            """)
    List<Reservation> searchReservations(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") ReservationStatus status,
            @Param("query") String query
    );

    @EntityGraph(attributePaths = {"room"})
    @Query("""
            SELECT r
            FROM Reservation r
            WHERE r.status IN :statuses
              AND r.checkInDate <= :endDate
              AND r.checkOutDate >= :startDate
            ORDER BY r.checkInDate ASC
            """)
    List<Reservation> findInDateRangeByStatuses(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("statuses") Collection<ReservationStatus> statuses
    );
}
