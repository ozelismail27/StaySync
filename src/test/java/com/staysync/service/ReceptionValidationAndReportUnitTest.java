package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.GuestDtos;
import com.staysync.dto.RoomDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@Tag("unit")
class ReceptionValidationAndReportUnitTest {

    private static Validator validator;

    @Mock
    private ReservationService reservationService;

    @Mock
    private RoomService mockRoomService;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private GuestRepository guestRepository;

    private ReceptionService receptionService;
    private RoomService roomService;
    private GuestService guestService;
    private ReportService reportService;

    private Room room;
    private Reservation reservation;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @BeforeEach
    void setUp() {
        receptionService = new ReceptionService(
                reservationService, mockRoomService, reservationRepository, roomRepository
        );
        roomService = new RoomService(roomRepository);
        guestService = new GuestService(guestRepository);
        reportService = new ReportService(reservationRepository, roomRepository);

        room = new Room("301", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 3, "Standart");
        room.setId(3L);

        reservation = new Reservation();
        reservation.setId(50L);
        reservation.setRoom(room);
        reservation.setStatus(ReservationStatus.CONFIRMED);
    }

    @Test
    void checkInThenCheckOutWithCleaningThenHousekeepingFullLifecycle() {
        when(reservationService.findById(50L)).thenReturn(reservation);
        when(mockRoomService.findById(3L)).thenReturn(room);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation checkedIn = receptionService.checkIn(50L);
        assertEquals(ReservationStatus.CHECKED_IN, checkedIn.getStatus());
        assertEquals(RoomStatus.OCCUPIED, room.getStatus());
        assertNotNull(checkedIn.getCheckedInAt());

        Reservation checkedOut = receptionService.checkOut(50L, true);
        assertEquals(ReservationStatus.CHECKED_OUT, checkedOut.getStatus());
        assertEquals(RoomStatus.OUT_OF_CHECKOUT, room.getStatus());
        assertNotNull(checkedOut.getCheckedOutAt());

        Room cleaned = receptionService.completeHousekeeping(3L);
        assertEquals(RoomStatus.AVAILABLE, cleaned.getStatus());
    }

    @Test
    void checkInFailsWhenReservationIsCancelledOrCheckedOut() {
        when(reservationService.findById(50L)).thenReturn(reservation);

        reservation.setStatus(ReservationStatus.CANCELLED);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(50L));

        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(50L));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void checkInFailsWhenRoomIsMaintenanceOrOccupied() {
        when(reservationService.findById(50L)).thenReturn(reservation);

        room.setStatus(RoomStatus.MAINTENANCE);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(50L));

        room.setStatus(RoomStatus.OCCUPIED);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(50L));

        verify(roomRepository, never()).save(any());
    }

    @Test
    void checkOutFailsWhenReservationIsPendingOrCheckedOut() {
        when(reservationService.findById(50L)).thenReturn(reservation);

        reservation.setStatus(ReservationStatus.PENDING);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkOut(50L, true));

        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkOut(50L, false));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void completeHousekeepingFailsWhenRoomIsAvailableOrMaintenance() {
        when(mockRoomService.findById(3L)).thenReturn(room);

        room.setStatus(RoomStatus.AVAILABLE);
        assertThrows(BusinessRuleException.class, () -> receptionService.completeHousekeeping(3L));

        room.setStatus(RoomStatus.MAINTENANCE);
        assertThrows(BusinessRuleException.class, () -> receptionService.completeHousekeeping(3L));

        verify(roomRepository, never()).save(any());
    }

    @Test
    void roomRequestValidationRejectsBlankNumberNullTypeAndNegativeCapacity() {
        var invalid = new RoomDtos.RoomRequest("", null, new BigDecimal("500.00"), -1, null, 1, null);
        Set<ConstraintViolation<RoomDtos.RoomRequest>> violations = validator.validate(invalid);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("roomNumber")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("roomType")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("capacity")));
    }

    @Test
    void roomServiceCreateRoomNormalizesRoomNumberAndRejectsDuplicate() {
        when(roomRepository.existsByRoomNumber("A101")).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        var req = new RoomDtos.RoomRequest(" a101 ", RoomType.DELUXE, new BigDecimal("2000.00"), 2, null, 1, "Oda");
        Room saved = roomService.createRoom(req);
        assertEquals("A101", saved.getRoomNumber());
        assertEquals(RoomStatus.AVAILABLE, saved.getStatus());

        when(roomRepository.existsByRoomNumber("A101")).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> roomService.createRoom(req));
    }

    @Test
    void roomServiceUpdateStatusAllowsAvailableToMaintenanceAndBlocksOccupied() {
        when(roomRepository.findById(3L)).thenReturn(Optional.of(room));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        Room updated = roomService.updateStatus(3L, RoomStatus.MAINTENANCE);
        assertEquals(RoomStatus.MAINTENANCE, updated.getStatus());

        room.setStatus(RoomStatus.OCCUPIED);
        assertThrows(BusinessRuleException.class, () -> roomService.updateStatus(3L, RoomStatus.AVAILABLE));
    }

    @Test
    void guestRequestValidationRejectsBlankNameAndMalformedEmail() {
        var invalid = new GuestDtos.GuestRequest("   ", "gecersiz-email", "0555", null, null);
        Set<ConstraintViolation<GuestDtos.GuestRequest>> violations = validator.validate(invalid);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("fullName")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("email")));
    }

    @Test
    void guestServiceCreateAndUpdateEnforceUniqueNormalizedEmail() {
        when(guestRepository.existsByEmailIgnoreCase("zeynep@example.com")).thenReturn(false);
        when(guestRepository.save(any(Guest.class))).thenAnswer(inv -> inv.getArgument(0));

        Guest created = guestService.createGuest(
                new GuestDtos.GuestRequest("  Zeynep Demir ", " ZEYNEP@EXAMPLE.COM ", " 0555 ", null, null)
        );
        created.setId(1L);
        assertEquals("Zeynep Demir", created.getFullName());
        assertEquals("zeynep@example.com", created.getEmail());

        Guest other = new Guest("Başka Misafir", "baska@example.com", null, null, null);
        other.setId(2L);
        when(guestRepository.findById(1L)).thenReturn(Optional.of(created));
        when(guestRepository.findByEmailIgnoreCase("baska@example.com")).thenReturn(Optional.of(other));

        assertThrows(BusinessRuleException.class, () -> guestService.updateGuest(
                1L, new GuestDtos.GuestRequest("Zeynep Demir", "baska@example.com", null, null, null)
        ));
    }

    @Test
    void reportProratesRevenueForReservationPartiallyOverlappingRange() {
        Room r1 = new Room("101", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 1, null);
        r1.setId(1L);

        // 4 nights total (Aug 30 -> Sep 3), totalAmount = 4000.00 -> 1000.00 per night
        Reservation res = new Reservation();
        res.setRoom(r1);
        res.setCheckInDate(LocalDate.of(2027, 8, 30));
        res.setCheckOutDate(LocalDate.of(2027, 9, 3));
        res.setTotalAmount(new BigDecimal("4000.00"));
        res.setStatus(ReservationStatus.CONFIRMED);

        LocalDate start = LocalDate.of(2027, 9, 1);
        LocalDate end = LocalDate.of(2027, 9, 2); // 2 nights overlap (Sep 1, Sep 2)

        when(roomRepository.findAllByOrderByRoomNumberAsc()).thenReturn(List.of(r1));
        when(reservationRepository.findInDateRangeByStatuses(eq(start), eq(end), any())).thenReturn(List.of(res));

        var report = reportService.generateReport(start, end);
        assertEquals(2L, report.roomNightsSold());
        assertEquals(0, new BigDecimal("2000.00").compareTo(report.totalRevenue()));
        assertEquals(100.0, report.occupancyRate(), 0.01);
    }

    @Test
    void reportBreaksDownRevenueAndRoomNightsByRoomType() {
        Room std = new Room("101", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 1, null);
        std.setId(1L);
        Room suite = new Room("501", RoomType.SUITE, new BigDecimal("3000.00"), 4, RoomStatus.AVAILABLE, 5, null);
        suite.setId(2L);

        Reservation rStd = new Reservation();
        rStd.setRoom(std);
        rStd.setCheckInDate(LocalDate.of(2027, 10, 1));
        rStd.setCheckOutDate(LocalDate.of(2027, 10, 2));
        rStd.setTotalAmount(new BigDecimal("1000.00"));
        rStd.setStatus(ReservationStatus.CHECKED_OUT);

        Reservation rSuite = new Reservation();
        rSuite.setRoom(suite);
        rSuite.setCheckInDate(LocalDate.of(2027, 10, 1));
        rSuite.setCheckOutDate(LocalDate.of(2027, 10, 3));
        rSuite.setTotalAmount(new BigDecimal("6000.00"));
        rSuite.setStatus(ReservationStatus.CHECKED_IN);

        LocalDate start = LocalDate.of(2027, 10, 1);
        LocalDate end = LocalDate.of(2027, 10, 2);

        when(roomRepository.findAllByOrderByRoomNumberAsc()).thenReturn(List.of(std, suite));
        when(reservationRepository.findInDateRangeByStatuses(eq(start), eq(end), any())).thenReturn(List.of(rStd, rSuite));

        var report = reportService.generateReport(start, end);
        assertEquals(0, new BigDecimal("7000.00").compareTo(report.totalRevenue()));
        assertEquals(3L, report.roomNightsSold());
        assertEquals(75.0, report.occupancyRate(), 0.01);

        var suiteRow = report.byRoomType().stream()
                .filter(row -> row.roomType() == RoomType.SUITE)
                .findFirst()
                .orElseThrow();
        assertEquals(2L, suiteRow.roomNightsSold());
        assertEquals(0, new BigDecimal("6000.00").compareTo(suiteRow.revenue()));
    }

    @Test
    void reportHandlesRoomsPresentWithZeroReservationsWithoutDivisionError() {
        LocalDate start = LocalDate.of(2027, 11, 1);
        LocalDate end = LocalDate.of(2027, 11, 3);

        when(roomRepository.findAllByOrderByRoomNumberAsc()).thenReturn(List.of(room));
        when(reservationRepository.findInDateRangeByStatuses(eq(start), eq(end), any())).thenReturn(List.of());

        var report = reportService.generateReport(start, end);
        assertEquals(1L, report.totalRooms());
        assertEquals(0L, report.roomNightsSold());
        assertEquals(0, BigDecimal.ZERO.compareTo(report.totalRevenue()));
        assertEquals(0, BigDecimal.ZERO.compareTo(report.averageDailyRate()));
        assertEquals(0.0, report.occupancyRate(), 0.01);
    }

    @Test
    void reportHandlesZeroRoomsAndZeroReservationsSafely() {
        LocalDate start = LocalDate.of(2027, 12, 1);
        LocalDate end = LocalDate.of(2027, 12, 5);

        when(roomRepository.findAllByOrderByRoomNumberAsc()).thenReturn(List.of());
        when(reservationRepository.findInDateRangeByStatuses(eq(start), eq(end), any())).thenReturn(List.of());

        var report = reportService.generateReport(start, end);
        assertEquals(0L, report.totalRooms());
        assertEquals(0L, report.reservationCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(report.averageDailyRate()));
        assertEquals(0.0, report.occupancyRate(), 0.01);
    }

    @Test
    void reportRejectsNullOrInvertedDateRange() {
        LocalDate date = LocalDate.of(2027, 12, 10);
        assertThrows(BusinessRuleException.class, () -> reportService.generateReport(null, date));
        assertThrows(BusinessRuleException.class, () -> reportService.generateReport(date, null));
        assertThrows(BusinessRuleException.class, () -> reportService.generateReport(date, date.minusDays(1)));
    }
}
