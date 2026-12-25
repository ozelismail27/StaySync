package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.dto.ReservationDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.exception.ReservationConflictException;
import com.staysync.exception.ResourceNotFoundException;
import com.staysync.repository.ReservationRepository;
import com.staysync.service.pricing.DynamicPricingService;
import com.staysync.service.pricing.PricingModels;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReservationService {

    private static final Set<ReservationStatus> BLOCKING_STATUSES =
            EnumSet.of(ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN);

    private final ReservationRepository reservationRepository;
    private final RoomService roomService;
    private final GuestService guestService;
    private final DynamicPricingService dynamicPricingService;

    public ReservationService(
            ReservationRepository reservationRepository,
            RoomService roomService,
            GuestService guestService,
            DynamicPricingService dynamicPricingService
    ) {
        this.reservationRepository = reservationRepository;
        this.roomService = roomService;
        this.guestService = guestService;
        this.dynamicPricingService = dynamicPricingService;
    }

    @Transactional(readOnly = true)
    public List<Reservation> findAll() {
        return reservationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Reservation> search(LocalDate fromDate, LocalDate toDate, ReservationStatus status, String query) {
        String normalizedQuery = query != null ? query.trim() : null;
        return reservationRepository.searchReservations(fromDate, toDate, status, normalizedQuery);
    }

    @Transactional(readOnly = true)
    public List<Reservation> findByRoomId(Long roomId) {
        return reservationRepository.findByRoomIdOrderByCheckInDateDesc(roomId);
    }

    @Transactional(readOnly = true)
    public List<Reservation> findTodayArrivals(LocalDate date) {
        return reservationRepository.findByCheckInDateAndStatusInOrderByRoomRoomNumberAsc(
                date, EnumSet.of(ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN)
        );
    }

    @Transactional(readOnly = true)
    public List<Reservation> findTodayDepartures(LocalDate date) {
        return reservationRepository.findByCheckOutDateAndStatusOrderByRoomRoomNumberAsc(
                date, ReservationStatus.CHECKED_IN
        );
    }

    @Transactional(readOnly = true)
    public Reservation findById(Long id) {
        return reservationRepository.findWithRoomById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Reservation> findByStatuses(Set<ReservationStatus> statuses) {
        return reservationRepository.findByStatusInOrderByCheckInDateAsc(statuses);
    }

    @Transactional(readOnly = true)
    public PricingModels.PriceCalculationResult quotePrice(Long roomId, LocalDate checkInDate, LocalDate checkOutDate) {
        Room room = roomService.findById(roomId);
        return dynamicPricingService.calculatePrice(room, checkInDate, checkOutDate);
    }

    @Transactional
    public Reservation createReservation(ReservationDtos.ReservationRequest request) {
        validateDates(request.checkInDate(), request.checkOutDate());

        Room room = roomService.findById(request.roomId());
        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            throw new BusinessRuleException("Room " + room.getRoomNumber() + " is currently under maintenance.");
        }
        if (request.guestCount() > room.getCapacity()) {
            throw new BusinessRuleException(
                    "Guest count (" + request.guestCount() + ") exceeds room capacity (" + room.getCapacity() + ")."
            );
        }

        ensureNoDateConflict(room.getId(), request.checkInDate(), request.checkOutDate(), null);

        Guest guest = resolveGuest(request);

        PricingModels.PriceCalculationResult priceResult = dynamicPricingService.calculatePrice(
                room, request.checkInDate(), request.checkOutDate()
        );

        Reservation reservation = new Reservation();
        reservation.setReservationCode(generateReservationCode());
        reservation.setRoom(room);
        reservation.setGuest(guest);
        reservation.setGuestName(guest.getFullName());
        reservation.setGuestEmail(guest.getEmail());
        reservation.setGuestPhone(guest.getPhone());
        reservation.setGuestCount(request.guestCount());
        reservation.setCheckInDate(request.checkInDate());
        reservation.setCheckOutDate(request.checkOutDate());
        reservation.setTotalAmount(priceResult.totalAmount());
        reservation.setPriceSummary(priceResult.summary());
        reservation.setStatus(request.confirmImmediately() ? ReservationStatus.CONFIRMED : ReservationStatus.PENDING);
        reservation.setNotes(request.notes());

        return reservationRepository.save(reservation);
    }

    private Guest resolveGuest(ReservationDtos.ReservationRequest request) {
        if (request.guestId() != null) {
            return guestService.findById(request.guestId());
        }
        return guestService.findOrCreateByEmail(request.guestName(), request.guestEmail(), request.guestPhone());
    }

    @Transactional
    public Reservation confirmReservation(Long reservationId) {
        Reservation reservation = findById(reservationId);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING reservations can be confirmed.");
        }

        ensureNoDateConflict(
                reservation.getRoom().getId(),
                reservation.getCheckInDate(),
                reservation.getCheckOutDate(),
                reservation.getId()
        );

        reservation.setStatus(ReservationStatus.CONFIRMED);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public Reservation cancelReservation(Long reservationId) {
        Reservation reservation = findById(reservationId);
        if (reservation.getStatus() == ReservationStatus.CHECKED_IN
                || reservation.getStatus() == ReservationStatus.CHECKED_OUT) {
            throw new BusinessRuleException("Cannot cancel a reservation that is already " + reservation.getStatus() + ".");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        return reservationRepository.save(reservation);
    }

    public void ensureNoDateConflict(Long roomId, LocalDate checkInDate, LocalDate checkOutDate, Long excludeId) {
        boolean conflict = reservationRepository.existsOverlappingReservation(
                roomId, checkInDate, checkOutDate, BLOCKING_STATUSES, excludeId
        );
        if (conflict) {
            throw new ReservationConflictException(
                    "Room already has an active/confirmed reservation overlapping " + checkInDate + " to " + checkOutDate + "."
            );
        }
    }

    private void validateDates(LocalDate checkInDate, LocalDate checkOutDate) {
        if (checkInDate == null || checkOutDate == null || !checkOutDate.isAfter(checkInDate)) {
            throw new BusinessRuleException("Check-out date must be after check-in date.");
        }
    }

    private String generateReservationCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "SS-" + datePart + "-" + randomPart;
    }
}
