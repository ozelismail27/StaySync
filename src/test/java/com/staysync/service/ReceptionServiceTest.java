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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReceptionServiceTest {

    @Mock
    private ReservationService reservationService;

    @Mock
    private RoomService roomService;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RoomRepository roomRepository;

    private ReceptionService receptionService;
    private Room room;
    private Reservation reservation;

    @BeforeEach
    void setUp() {
        receptionService = new ReceptionService(
                reservationService, roomService, reservationRepository, roomRepository
        );
        room = new Room("201", RoomType.DELUXE, new BigDecimal("2500.00"), 3, RoomStatus.AVAILABLE, 2, "Deluxe");
        room.setId(2L);

        reservation = new Reservation();
        reservation.setId(100L);
        reservation.setRoom(room);
        reservation.setStatus(ReservationStatus.CONFIRMED);
    }

    @Test
    void checkInUpdatesReservationToCheckedInAndRoomToOccupied() {
        when(reservationService.findById(100L)).thenReturn(reservation);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation result = receptionService.checkIn(100L);

        assertEquals(ReservationStatus.CHECKED_IN, result.getStatus());
        assertEquals(RoomStatus.OCCUPIED, room.getStatus());
        assertNotNull(result.getCheckedInAt());
    }

    @Test
    void cannotCheckInCheckedOutOrPendingReservation() {
        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        when(reservationService.findById(100L)).thenReturn(reservation);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(100L));

        reservation.setStatus(ReservationStatus.PENDING);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(100L));
    }

    @Test
    void cannotCheckInWhenRoomIsInMaintenanceOrOccupied() {
        room.setStatus(RoomStatus.MAINTENANCE);
        when(reservationService.findById(100L)).thenReturn(reservation);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(100L));

        room.setStatus(RoomStatus.OCCUPIED);
        assertThrows(BusinessRuleException.class, () -> receptionService.checkIn(100L));
    }

    @Test
    void checkOutWithCleaningSetsRoomToOutOfCheckout() {
        reservation.setStatus(ReservationStatus.CHECKED_IN);
        room.setStatus(RoomStatus.OCCUPIED);

        when(reservationService.findById(100L)).thenReturn(reservation);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation result = receptionService.checkOut(100L, true);

        assertEquals(ReservationStatus.CHECKED_OUT, result.getStatus());
        assertEquals(RoomStatus.OUT_OF_CHECKOUT, room.getStatus());
        assertNotNull(result.getCheckedOutAt());
    }

    @Test
    void checkOutWithoutCleaningSetsRoomDirectlyToAvailable() {
        reservation.setStatus(ReservationStatus.CHECKED_IN);
        room.setStatus(RoomStatus.OCCUPIED);

        when(reservationService.findById(100L)).thenReturn(reservation);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation result = receptionService.checkOut(100L, false);

        assertEquals(ReservationStatus.CHECKED_OUT, result.getStatus());
        assertEquals(RoomStatus.AVAILABLE, room.getStatus());
    }

    @Test
    void cannotCheckOutReservationThatIsNotCheckedIn() {
        reservation.setStatus(ReservationStatus.CONFIRMED);
        when(reservationService.findById(100L)).thenReturn(reservation);

        assertThrows(BusinessRuleException.class, () -> receptionService.checkOut(100L, true));
    }

    @Test
    void completeHousekeepingTransitionsOutOfCheckoutRoomToAvailable() {
        room.setStatus(RoomStatus.OUT_OF_CHECKOUT);
        when(roomService.findById(2L)).thenReturn(room);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        Room updated = receptionService.completeHousekeeping(2L);
        assertEquals(RoomStatus.AVAILABLE, updated.getStatus());
    }

    @Test
    void completeHousekeepingThrowsWhenRoomIsNotOutOfCheckout() {
        room.setStatus(RoomStatus.OCCUPIED);
        when(roomService.findById(2L)).thenReturn(room);

        assertThrows(BusinessRuleException.class, () -> receptionService.completeHousekeeping(2L));
    }
}
