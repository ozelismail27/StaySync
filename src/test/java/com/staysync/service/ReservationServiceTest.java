package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.ReservationDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.exception.ReservationConflictException;
import com.staysync.repository.ReservationRepository;
import com.staysync.service.pricing.DynamicPricingService;
import com.staysync.service.pricing.PricingModels;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RoomService roomService;

    @Mock
    private GuestService guestService;

    @Mock
    private DynamicPricingService dynamicPricingService;

    private ReservationService reservationService;
    private Room room;
    private Guest guest;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(
                reservationRepository, roomService, guestService, dynamicPricingService
        );
        room = new Room("101", RoomType.STANDARD, new BigDecimal("1500.00"), 2, RoomStatus.AVAILABLE, 1, "Room 101");
        room.setId(1L);
        guest = new Guest("Ali Veli", "ali@example.com", "5551112233", null, null);
        guest.setId(10L);
    }

    @Test
    void throwsConflictWhenOverlappingConfirmedOrCheckedInReservationExists() {
        LocalDate checkIn = LocalDate.of(2026, 8, 10);
        LocalDate checkOut = LocalDate.of(2026, 8, 13);

        when(roomService.findById(1L)).thenReturn(room);
        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), isNull()
        )).thenReturn(true);

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ali Veli", "ali@example.com", null, 2, checkIn, checkOut, true, null
        );

        assertThrows(ReservationConflictException.class, () -> reservationService.createReservation(request));
    }

    @Test
    void allowsBackToBackReservationWhenCheckOutEqualsCheckIn() {
        LocalDate checkIn = LocalDate.of(2026, 8, 13);
        LocalDate checkOut = LocalDate.of(2026, 8, 15);

        when(roomService.findById(1L)).thenReturn(room);
        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), isNull()
        )).thenReturn(false);
        when(guestService.findOrCreateByEmail("Ali Veli", "ali@example.com", null)).thenReturn(guest);
        when(dynamicPricingService.calculatePrice(room, checkIn, checkOut))
                .thenReturn(new PricingModels.PriceCalculationResult(
                        new BigDecimal("3000.00"), new BigDecimal("3000.00"), new BigDecimal("3000.00"),
                        2L, List.of(), List.of(), "2 nights"
                ));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ali Veli", "ali@example.com", null, 2, checkIn, checkOut, true, null
        );

        Reservation created = reservationService.createReservation(request);
        assertEquals(ReservationStatus.CONFIRMED, created.getStatus());
        assertEquals(new BigDecimal("3000.00"), created.getTotalAmount());
    }

    @Test
    void throwsExceptionWhenGuestCountExceedsRoomCapacity() {
        when(roomService.findById(1L)).thenReturn(room);

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ali Veli", "ali@example.com", null, 3,
                LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 12), true, null
        );

        assertThrows(BusinessRuleException.class, () -> reservationService.createReservation(request));
    }

    @Test
    void throwsExceptionWhenRoomIsUnderMaintenance() {
        room.setStatus(RoomStatus.MAINTENANCE);
        when(roomService.findById(1L)).thenReturn(room);

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ali Veli", "ali@example.com", null, 2,
                LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 12), true, null
        );

        assertThrows(BusinessRuleException.class, () -> reservationService.createReservation(request));
    }

    @Test
    @SuppressWarnings("unchecked")
    void cancelledReservationIsNotIncludedInBlockingStatuses() {
        LocalDate checkIn = LocalDate.of(2026, 8, 10);
        LocalDate checkOut = LocalDate.of(2026, 8, 12);

        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), isNull()
        )).thenReturn(false);

        reservationService.ensureNoDateConflict(1L, checkIn, checkOut, null);

        ArgumentCaptor<Set<ReservationStatus>> statusCaptor = ArgumentCaptor.forClass(Set.class);
        verify(reservationRepository).existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), statusCaptor.capture(), isNull()
        );
        Set<ReservationStatus> blocking = statusCaptor.getValue();
        assertTrue(blocking.contains(ReservationStatus.CONFIRMED));
        assertTrue(blocking.contains(ReservationStatus.CHECKED_IN));
        assertFalse(blocking.contains(ReservationStatus.CANCELLED));
    }

    @Test
    void cancelReservationChangesStatusToCancelledWhenPendingOrConfirmed() {
        Reservation reservation = new Reservation();
        reservation.setId(5L);
        reservation.setRoom(room);
        reservation.setStatus(ReservationStatus.CONFIRMED);

        when(reservationRepository.findWithRoomById(5L)).thenReturn(java.util.Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation cancelled = reservationService.cancelReservation(5L);
        assertEquals(ReservationStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void cannotCancelAlreadyCheckedInReservation() {
        Reservation reservation = new Reservation();
        reservation.setId(6L);
        reservation.setRoom(room);
        reservation.setStatus(ReservationStatus.CHECKED_IN);

        when(reservationRepository.findWithRoomById(6L)).thenReturn(java.util.Optional.of(reservation));

        assertThrows(BusinessRuleException.class, () -> reservationService.cancelReservation(6L));
    }
}
