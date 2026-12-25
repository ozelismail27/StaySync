package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.AdjustmentType;
import com.staysync.domain.enums.PricingRuleType;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.ReservationDtos;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.PricingRuleRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoomRepository roomRepository;
    private final GuestRepository guestRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;
    private final boolean seedSampleData;

    public DataInitializer(
            RoomRepository roomRepository,
            GuestRepository guestRepository,
            PricingRuleRepository pricingRuleRepository,
            ReservationRepository reservationRepository,
            ReservationService reservationService,
            @Value("${staysync.seed-sample-data:true}") boolean seedSampleData
    ) {
        this.roomRepository = roomRepository;
        this.guestRepository = guestRepository;
        this.pricingRuleRepository = pricingRuleRepository;
        this.reservationRepository = reservationRepository;
        this.reservationService = reservationService;
        this.seedSampleData = seedSampleData;
    }

    @Override
    public void run(String... args) {
        if (!seedSampleData) {
            return;
        }

        if (roomRepository.count() == 0) {
            roomRepository.saveAll(List.of(
                    new Room("101", RoomType.STANDARD, new BigDecimal("1800.00"), 2, RoomStatus.AVAILABLE, 1, "Garden view standard double room"),
                    new Room("102", RoomType.STANDARD, new BigDecimal("1850.00"), 2, RoomStatus.AVAILABLE, 1, "Twin bed standard room"),
                    new Room("201", RoomType.DELUXE, new BigDecimal("2900.00"), 3, RoomStatus.AVAILABLE, 2, "City view deluxe room with balcony"),
                    new Room("202", RoomType.DELUXE, new BigDecimal("3100.00"), 3, RoomStatus.OUT_OF_CHECKOUT, 2, "Corner deluxe room"),
                    new Room("301", RoomType.SUITE, new BigDecimal("5200.00"), 4, RoomStatus.AVAILABLE, 3, "Panoramic terrace suite"),
                    new Room("302", RoomType.SUITE, new BigDecimal("5500.00"), 4, RoomStatus.MAINTENANCE, 3, "Executive suite under scheduled maintenance")
            ));
        }

        if (pricingRuleRepository.count() == 0) {
            PricingRule weekend = new PricingRule();
            weekend.setName("Weekend Surge (Fri-Sat)");
            weekend.setRuleType(PricingRuleType.WEEKEND);
            weekend.setAdjustmentType(AdjustmentType.PERCENTAGE);
            weekend.setAdjustmentValue(new BigDecimal("20.00"));
            weekend.setPriority(10);
            weekend.setActive(true);
            weekend.setDescription("20% increase on Friday and Saturday nights");

            PricingRule highSeason = new PricingRule();
            highSeason.setName("High Season Multiplier");
            highSeason.setRuleType(PricingRuleType.SEASONAL);
            highSeason.setAdjustmentType(AdjustmentType.MULTIPLIER);
            highSeason.setAdjustmentValue(new BigDecimal("1.25"));
            highSeason.setStartDate(LocalDate.now().minusDays(7));
            highSeason.setEndDate(LocalDate.now().plusDays(45));
            highSeason.setPriority(20);
            highSeason.setActive(true);
            highSeason.setDescription("Seasonal 1.25x multiplier for peak dates");

            PricingRule longStay = new PricingRule();
            longStay.setName("Long Stay Discount (5+ Nights)");
            longStay.setRuleType(PricingRuleType.LONG_STAY);
            longStay.setAdjustmentType(AdjustmentType.PERCENTAGE);
            longStay.setAdjustmentValue(new BigDecimal("-10.00"));
            longStay.setMinNights(5);
            longStay.setPriority(50);
            longStay.setActive(true);
            longStay.setDescription("10% discount on stays of 5 nights or more");

            PricingRule earlyBird = new PricingRule();
            earlyBird.setName("Early Booking Discount (14+ Days)");
            earlyBird.setRuleType(PricingRuleType.EARLY_LATE_BOOKING);
            earlyBird.setAdjustmentType(AdjustmentType.PERCENTAGE);
            earlyBird.setAdjustmentValue(new BigDecimal("-8.00"));
            earlyBird.setMinDaysBeforeCheckIn(14);
            earlyBird.setPriority(60);
            earlyBird.setActive(true);
            earlyBird.setDescription("8% discount when booked at least 14 days in advance");

            pricingRuleRepository.saveAll(List.of(weekend, highSeason, longStay, earlyBird));
        }

        if (guestRepository.count() == 0) {
            guestRepository.saveAll(List.of(
                    new Guest("Ayse Yilmaz", "ayse.yilmaz@example.com", "+90 555 111 2233", "11122233344", "VIP guest"),
                    new Guest("Mehmet Kaya", "mehmet.kaya@example.com", "+90 555 444 5566", "22233344455", "Prefers high floor"),
                    new Guest("Zeynep Demir", "zeynep.demir@example.com", "+90 555 777 8899", "33344455566", "Corporate account")
            ));
        }

        if (reservationRepository.count() == 0) {
            Room room101 = roomRepository.findByRoomNumber("101").orElse(null);
            Room room201 = roomRepository.findByRoomNumber("201").orElse(null);
            if (room101 != null) {
                reservationService.createReservation(new ReservationDtos.ReservationRequest(
                        room101.getId(),
                        "Ayse Yilmaz",
                        "ayse.yilmaz@example.com",
                        "+90 555 111 2233",
                        2,
                        LocalDate.now(),
                        LocalDate.now().plusDays(3),
                        true,
                        "Late afternoon arrival"
                ));
            }
            if (room201 != null) {
                reservationService.createReservation(new ReservationDtos.ReservationRequest(
                        room201.getId(),
                        "Mehmet Kaya",
                        "mehmet.kaya@example.com",
                        "+90 555 444 5566",
                        2,
                        LocalDate.now().plusDays(1),
                        LocalDate.now().plusDays(6),
                        false,
                        "High floor requested"
                ));
            }
        }
    }
}
