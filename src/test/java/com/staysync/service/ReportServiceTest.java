package com.staysync.service;

import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RoomRepository roomRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(reservationRepository, roomRepository);
    }

    @Test
    void calculatesRevenueOccupancyAndAverageDailyRateCorrectly() {
        Room r1 = new Room("101", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 1, null);
        r1.setId(1L);
        Room r2 = new Room("201", RoomType.DELUXE, new BigDecimal("2000.00"), 3, RoomStatus.AVAILABLE, 2, null);
        r2.setId(2L);

        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 2); // 2 days * 2 rooms = 4 room-nights capacity

        Reservation res = new Reservation();
        res.setRoom(r1);
        res.setCheckInDate(LocalDate.of(2026, 9, 1));
        res.setCheckOutDate(LocalDate.of(2026, 9, 3)); // 2 nights inside [Sep 1, Sep 2]
        res.setTotalAmount(new BigDecimal("2400.00"));
        res.setStatus(ReservationStatus.CONFIRMED);

        when(roomRepository.findAllByOrderByRoomNumberAsc()).thenReturn(List.of(r1, r2));
        when(reservationRepository.findInDateRangeByStatuses(eq(start), eq(end), any())).thenReturn(List.of(res));

        var report = reportService.generateReport(start, end);

        assertEquals(2L, report.totalRooms());
        assertEquals(2L, report.roomNightsSold());
        assertEquals(new BigDecimal("2400.00"), report.totalRevenue());
        assertEquals(new BigDecimal("1200.00"), report.averageDailyRate());
        assertEquals(50.0, report.occupancyRate());
    }

    @Test
    void handlesZeroRoomsAndZeroReservationsWithoutDivisionByZero() {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 5);

        when(roomRepository.findAllByOrderByRoomNumberAsc()).thenReturn(List.of());
        when(reservationRepository.findInDateRangeByStatuses(eq(start), eq(end), any())).thenReturn(List.of());

        var report = reportService.generateReport(start, end);

        assertEquals(0L, report.totalRooms());
        assertEquals(0L, report.roomNightsSold());
        assertEquals(new BigDecimal("0.00"), report.totalRevenue());
        assertEquals(new BigDecimal("0.00"), report.averageDailyRate());
        assertEquals(0.0, report.occupancyRate());
    }

    @Test
    void throwsExceptionWhenEndDateIsBeforeStartDate() {
        LocalDate start = LocalDate.of(2026, 9, 10);
        LocalDate end = LocalDate.of(2026, 9, 5);

        assertThrows(BusinessRuleException.class, () -> reportService.generateReport(start, end));
    }
}
