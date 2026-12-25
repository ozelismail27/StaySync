package com.staysync.dto;

import com.staysync.domain.entity.Reservation;
import com.staysync.domain.enums.ReservationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ReservationDtos {

    private ReservationDtos() {
    }

    public record ReservationRequest(
            @NotNull(message = "Room ID is required")
            Long roomId,

            Long guestId,

            @NotBlank(message = "Guest name is required")
            String guestName,

            @NotBlank(message = "Guest email is required")
            @Email(message = "Valid email is required")
            String guestEmail,

            String guestPhone,

            @NotNull(message = "Guest count is required")
            @Min(value = 1, message = "Guest count must be at least 1")
            Integer guestCount,

            @NotNull(message = "Check-in date is required")
            LocalDate checkInDate,

            @NotNull(message = "Check-out date is required")
            LocalDate checkOutDate,

            boolean confirmImmediately,
            String notes
    ) {
        public ReservationRequest(
                Long roomId,
                String guestName,
                String guestEmail,
                String guestPhone,
                Integer guestCount,
                LocalDate checkInDate,
                LocalDate checkOutDate,
                boolean confirmImmediately,
                String notes
        ) {
            this(roomId, null, guestName, guestEmail, guestPhone, guestCount, checkInDate, checkOutDate, confirmImmediately, notes);
        }
    }

    public record PriceQuoteRequest(
            @NotNull(message = "Room ID is required")
            Long roomId,

            @NotNull(message = "Check-in date is required")
            LocalDate checkInDate,

            @NotNull(message = "Check-out date is required")
            LocalDate checkOutDate
    ) {
    }

    public record CheckOutRequest(
            boolean requiresCleaning
    ) {
    }

    public record ReservationResponse(
            Long id,
            String reservationCode,
            Long roomId,
            String roomNumber,
            String roomType,
            Long guestId,
            String guestName,
            String guestEmail,
            String guestPhone,
            Integer guestCount,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            long nights,
            BigDecimal totalAmount,
            String priceSummary,
            ReservationStatus status,
            String notes,
            LocalDateTime checkedInAt,
            LocalDateTime checkedOutAt
    ) {
        public static ReservationResponse from(Reservation reservation) {
            return new ReservationResponse(
                    reservation.getId(),
                    reservation.getReservationCode(),
                    reservation.getRoom().getId(),
                    reservation.getRoom().getRoomNumber(),
                    reservation.getRoom().getRoomType().name(),
                    reservation.getGuest() != null ? reservation.getGuest().getId() : null,
                    reservation.getGuestName(),
                    reservation.getGuestEmail(),
                    reservation.getGuestPhone(),
                    reservation.getGuestCount(),
                    reservation.getCheckInDate(),
                    reservation.getCheckOutDate(),
                    reservation.getNights(),
                    reservation.getTotalAmount(),
                    reservation.getPriceSummary(),
                    reservation.getStatus(),
                    reservation.getNotes(),
                    reservation.getCheckedInAt(),
                    reservation.getCheckedOutAt()
            );
        }
    }
}
