package com.staysync.service;

import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReportService {

    private static final Set<ReservationStatus> REVENUE_STATUSES = EnumSet.of(
            ReservationStatus.CONFIRMED,
            ReservationStatus.CHECKED_IN,
            ReservationStatus.CHECKED_OUT
    );

    public record RoomTypeRevenue(
            RoomType roomType,
            long reservationCount,
            long roomNightsSold,
            BigDecimal revenue
    ) {
    }

    public record DailyOccupancyRow(
            LocalDate date,
            long occupiedRooms,
            long totalRooms,
            double occupancyRate
    ) {
    }

    public record RevenueOccupancyReport(
            LocalDate startDate,
            LocalDate endDate,
            long totalDays,
            long totalRooms,
            long reservationCount,
            long roomNightsSold,
            BigDecimal totalRevenue,
            BigDecimal averageDailyRate,
            double occupancyRate,
            List<RoomTypeRevenue> byRoomType,
            List<DailyOccupancyRow> dailyOccupancy
    ) {
    }

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;

    public ReportService(ReservationRepository reservationRepository, RoomRepository roomRepository) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public RevenueOccupancyReport generateReport(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new BusinessRuleException("Bitiş tarihi başlangıç tarihinden önce olamaz.");
        }

        List<Room> allRooms = roomRepository.findAllByOrderByRoomNumberAsc();
        long totalRooms = allRooms.size();
        long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;

        List<Reservation> reservations = reservationRepository.findInDateRangeByStatuses(
                startDate, endDate, REVENUE_STATUSES
        );

        BigDecimal totalRevenue = BigDecimal.ZERO;
        long totalRoomNightsSold = 0;

        Map<RoomType, List<Reservation>> groupedByType = new EnumMap<>(RoomType.class);
        for (RoomType type : RoomType.values()) {
            groupedByType.put(type, new ArrayList<>());
        }

        for (Reservation reservation : reservations) {
            long overlapNights = calculateOverlapNights(reservation, startDate, endDate);
            if (overlapNights <= 0) {
                continue;
            }
            long totalNights = Math.max(1, reservation.getNights());
            BigDecimal proratedRevenue = reservation.getTotalAmount()
                    .multiply(BigDecimal.valueOf(overlapNights))
                    .divide(BigDecimal.valueOf(totalNights), 2, RoundingMode.HALF_UP);

            totalRevenue = totalRevenue.add(proratedRevenue);
            totalRoomNightsSold += overlapNights;
            groupedByType.get(reservation.getRoom().getRoomType()).add(reservation);
        }

        List<RoomTypeRevenue> byRoomType = new ArrayList<>();
        for (RoomType type : RoomType.values()) {
            List<Reservation> typeReservations = groupedByType.get(type);
            long nights = 0;
            BigDecimal rev = BigDecimal.ZERO;
            for (Reservation res : typeReservations) {
                long overlapNights = calculateOverlapNights(res, startDate, endDate);
                nights += overlapNights;
                long totalNights = Math.max(1, res.getNights());
                rev = rev.add(
                        res.getTotalAmount()
                                .multiply(BigDecimal.valueOf(overlapNights))
                                .divide(BigDecimal.valueOf(totalNights), 2, RoundingMode.HALF_UP)
                );
            }
            byRoomType.add(new RoomTypeRevenue(type, typeReservations.size(), nights, rev));
        }

        List<DailyOccupancyRow> dailyOccupancy = new ArrayList<>();
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            LocalDate day = cursor;
            long occupied = reservations.stream()
                    .filter(r -> !r.getCheckInDate().isAfter(day) && r.getCheckOutDate().isAfter(day))
                    .map(r -> r.getRoom().getId())
                    .distinct()
                    .count();
            double rate = totalRooms > 0 ? Math.round((occupied * 10000.0) / totalRooms) / 100.0 : 0.0;
            dailyOccupancy.add(new DailyOccupancyRow(day, occupied, totalRooms, rate));
            cursor = cursor.plusDays(1);
        }

        long capacityRoomNights = totalRooms * totalDays;
        double occupancyRate = capacityRoomNights > 0
                ? Math.round((totalRoomNightsSold * 10000.0) / capacityRoomNights) / 100.0
                : 0.0;

        BigDecimal averageDailyRate = totalRoomNightsSold > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalRoomNightsSold), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return new RevenueOccupancyReport(
                startDate,
                endDate,
                totalDays,
                totalRooms,
                reservations.size(),
                totalRoomNightsSold,
                totalRevenue.setScale(2, RoundingMode.HALF_UP),
                averageDailyRate,
                occupancyRate,
                byRoomType,
                dailyOccupancy
        );
    }

    private long calculateOverlapNights(Reservation reservation, LocalDate startDate, LocalDate endDate) {
        LocalDate effectiveStart = reservation.getCheckInDate().isAfter(startDate)
                ? reservation.getCheckInDate()
                : startDate;
        LocalDate effectiveEnd = reservation.getCheckOutDate().isBefore(endDate.plusDays(1))
                ? reservation.getCheckOutDate()
                : endDate.plusDays(1);
        long nights = ChronoUnit.DAYS.between(effectiveStart, effectiveEnd);
        return Math.max(0, nights);
    }
}
