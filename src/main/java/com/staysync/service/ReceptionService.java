package com.staysync.service;

import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReceptionService {

    private final ReservationService reservationService;
    private final RoomService roomService;
    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;

    public ReceptionService(
            ReservationService reservationService,
            RoomService roomService,
            ReservationRepository reservationRepository,
            RoomRepository roomRepository
    ) {
        this.reservationService = reservationService;
        this.roomService = roomService;
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional
    public Reservation checkIn(Long reservationId) {
        Reservation reservation = reservationService.findById(reservationId);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new BusinessRuleException(
                    "Only CONFIRMED reservations can be checked in. Current status: " + reservation.getStatus()
            );
        }

        Room room = reservation.getRoom();
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BusinessRuleException(
                    "Room " + room.getRoomNumber() + " is not AVAILABLE for check-in (current status: " + room.getStatus() + ")."
            );
        }

        room.setStatus(RoomStatus.OCCUPIED);
        reservation.setStatus(ReservationStatus.CHECKED_IN);
        reservation.setCheckedInAt(LocalDateTime.now());

        roomRepository.save(room);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public Reservation checkOut(Long reservationId, boolean requiresCleaning) {
        Reservation reservation = reservationService.findById(reservationId);
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new BusinessRuleException(
                    "Only CHECKED_IN reservations can be checked out. Current status: " + reservation.getStatus()
            );
        }

        Room room = reservation.getRoom();
        room.setStatus(requiresCleaning ? RoomStatus.OUT_OF_CHECKOUT : RoomStatus.AVAILABLE);

        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        reservation.setCheckedOutAt(LocalDateTime.now());

        roomRepository.save(room);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public Room completeHousekeeping(Long roomId) {
        Room room = roomService.findById(roomId);
        if (room.getStatus() != RoomStatus.OUT_OF_CHECKOUT) {
            throw new BusinessRuleException(
                    "Room " + room.getRoomNumber() + " is not in OUT_OF_CHECKOUT status."
            );
        }
        room.setStatus(RoomStatus.AVAILABLE);
        return roomRepository.save(room);
    }
}
