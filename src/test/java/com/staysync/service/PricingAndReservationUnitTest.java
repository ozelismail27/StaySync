package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.AdjustmentType;
import com.staysync.domain.enums.PricingRuleType;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.ReservationDtos;
import com.staysync.dto.RoomDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.exception.ReservationConflictException;
import com.staysync.repository.PricingRuleRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.service.pricing.DynamicPricingService;
import com.staysync.service.pricing.EarlyLateBookingPricingStrategy;
import com.staysync.service.pricing.LongStayPricingStrategy;
import com.staysync.service.pricing.PricingModels;
import com.staysync.service.pricing.SeasonalPricingStrategy;
import com.staysync.service.pricing.WeekendPricingStrategy;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@Tag("unit")
class PricingAndReservationUnitTest {

    private static Validator validator;

    @Mock
    private PricingRuleRepository pricingRuleRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RoomService roomService;

    @Mock
    private GuestService guestService;

    private DynamicPricingService dynamicPricingService;
    private ReservationService reservationService;
    private Room standardRoom;
    private Guest sampleGuest;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @BeforeEach
    void setUp() {
        dynamicPricingService = new DynamicPricingService(
                pricingRuleRepository,
                List.of(new SeasonalPricingStrategy(), new WeekendPricingStrategy()),
                List.of(new LongStayPricingStrategy(), new EarlyLateBookingPricingStrategy())
        );
        reservationService = new ReservationService(
                reservationRepository,
                roomService,
                guestService,
                dynamicPricingService
        );
        standardRoom = new Room("101", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 1, "Standard");
        standardRoom.setId(1L);
        sampleGuest = new Guest("Ayşe Kaya", "ayse@example.com", "05551112233", null, null);
        sampleGuest.setId(10L);
    }

    private PricingRule createRule(
            String name,
            PricingRuleType ruleType,
            AdjustmentType adjustmentType,
            String value
    ) {
        PricingRule rule = new PricingRule();
        rule.setName(name);
        rule.setRuleType(ruleType);
        rule.setAdjustmentType(adjustmentType);
        rule.setAdjustmentValue(new BigDecimal(value));
        rule.setActive(true);
        return rule;
    }

    @Test
    void weekdayOnlyStayUsesBaseRateWithoutWeekendRule() {
        PricingRule weekendRule = createRule("Hafta Sonu +25%", PricingRuleType.WEEKEND, AdjustmentType.PERCENTAGE, "25.00");
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(weekendRule));

        // 2027-06-07 (Mon) -> 2027-06-10 (Thu) = 3 weekday nights
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 6, 7),
                LocalDate.of(2027, 6, 10)
        );

        assertEquals(3L, result.nights());
        assertEquals(new BigDecimal("3000.00"), result.totalAmount());
    }

    @Test
    void weekendRuleAppliesOnlyToFridayAndSaturdayNights() {
        PricingRule weekendRule = createRule("Hafta Sonu 1.3x", PricingRuleType.WEEKEND, AdjustmentType.MULTIPLIER, "1.30");
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(weekendRule));

        // Thu 2027-06-10 (1000), Fri 2027-06-11 (1300), Sat 2027-06-12 (1300), Sun 2027-06-13 (1000) -> 4600.00
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 6, 10),
                LocalDate.of(2027, 6, 14)
        );

        assertEquals(4L, result.nights());
        assertEquals(new BigDecimal("4600.00"), result.totalAmount());
    }

    @Test
    void seasonalMultiplierAppliesAcrossEntireSeason() {
        PricingRule summerRule = createRule("Yüksek Sezon 1.5x", PricingRuleType.SEASONAL, AdjustmentType.MULTIPLIER, "1.50");
        summerRule.setStartDate(LocalDate.of(2027, 7, 1));
        summerRule.setEndDate(LocalDate.of(2027, 8, 31));
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(summerRule));

        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 7, 5),
                LocalDate.of(2027, 7, 8)
        );

        assertEquals(3L, result.nights());
        assertEquals(new BigDecimal("4500.00"), result.totalAmount());
    }

    @Test
    void seasonTransitionAppliesMultiplierOnlyToInSeasonNights() {
        PricingRule summerRule = createRule("Temmuz Sezonu 1.4x", PricingRuleType.SEASONAL, AdjustmentType.MULTIPLIER, "1.40");
        summerRule.setStartDate(LocalDate.of(2027, 7, 1));
        summerRule.setEndDate(LocalDate.of(2027, 7, 31));
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(summerRule));

        // Jun 29 (1000), Jun 30 (1000), Jul 1 (1400), Jul 2 (1400) -> 4800.00
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 6, 29),
                LocalDate.of(2027, 7, 3)
        );

        assertEquals(4L, result.nights());
        assertEquals(new BigDecimal("4800.00"), result.totalAmount());
    }

    @Test
    void longStayRuleAppliesOnlyWhenNightsReachMinimum() {
        PricingRule longStay = createRule("4+ Gece -15%", PricingRuleType.LONG_STAY, AdjustmentType.PERCENTAGE, "-15.00");
        longStay.setMinNights(4);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(longStay));

        var shortStay = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 6, 1),
                LocalDate.of(2027, 6, 4)
        );
        var qualifiedStay = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 6, 1),
                LocalDate.of(2027, 6, 5)
        );

        assertEquals(new BigDecimal("3000.00"), shortStay.totalAmount());
        assertEquals(new BigDecimal("3400.00"), qualifiedStay.totalAmount());
    }

    @Test
    void combinedSeasonalWeekendAndLongStayRulesStackInOrder() {
        PricingRule season = createRule("Sezon +20%", PricingRuleType.SEASONAL, AdjustmentType.PERCENTAGE, "20.00");
        season.setStartDate(LocalDate.of(2027, 7, 1));
        season.setEndDate(LocalDate.of(2027, 7, 31));
        PricingRule weekend = createRule("Hafta Sonu +10%", PricingRuleType.WEEKEND, AdjustmentType.PERCENTAGE, "10.00");
        PricingRule longStay = createRule("4+ Gece -10%", PricingRuleType.LONG_STAY, AdjustmentType.PERCENTAGE, "-10.00");
        longStay.setMinNights(4);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc())
                .thenReturn(List.of(season, weekend, longStay));

        // 2027-07-01 (Thu): 1200, 07-02 (Fri): 1320, 07-03 (Sat): 1320, 07-04 (Sun): 1200 -> 5040.00 * 0.90 = 4536.00
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 7, 1),
                LocalDate.of(2027, 7, 5)
        );

        assertEquals(new BigDecimal("5040.00"), result.nightlyTotal());
        assertEquals(new BigDecimal("4536.00"), result.totalAmount());
    }

    @Test
    void invalidDateRangeThrowsBusinessRuleException() {
        LocalDate date = LocalDate.of(2027, 6, 15);
        assertThrows(BusinessRuleException.class,
                () -> dynamicPricingService.calculatePrice(standardRoom, date, date));
        assertThrows(BusinessRuleException.class,
                () -> dynamicPricingService.calculatePrice(standardRoom, date, date.minusDays(2)));
        assertThrows(BusinessRuleException.class,
                () -> dynamicPricingService.calculatePrice(standardRoom, null, date));
    }

    @Test
    void zeroAndNegativeAdjustedPricesAreClampedAndInvalidRoomPriceRejectedByValidation() {
        PricingRule negativeMultiplier = createRule("Negatif Çarpan", PricingRuleType.SEASONAL, AdjustmentType.MULTIPLIER, "-0.50");
        negativeMultiplier.setStartDate(LocalDate.of(2027, 6, 1));
        negativeMultiplier.setEndDate(LocalDate.of(2027, 6, 5));
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(negativeMultiplier));

        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2027, 6, 1),
                LocalDate.of(2027, 6, 3)
        );
        assertEquals(new BigDecimal("0.00"), result.totalAmount());

        var zeroPriceRoom = new RoomDtos.RoomRequest("102", RoomType.STANDARD, BigDecimal.ZERO, 2, null, 1, null);
        var negativePriceRoom = new RoomDtos.RoomRequest("103", RoomType.STANDARD, new BigDecimal("-100.00"), 2, null, 1, null);
        assertFalse(validator.validate(zeroPriceRoom).isEmpty());
        assertFalse(validator.validate(negativePriceRoom).isEmpty());
    }

    @Test
    void rejectsOverlappingReservationWithConflictException() {
        LocalDate checkIn = LocalDate.of(2027, 8, 10);
        LocalDate checkOut = LocalDate.of(2027, 8, 14);

        when(roomService.findById(1L)).thenReturn(standardRoom);
        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), isNull()
        )).thenReturn(true);

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ayşe Kaya", "ayse@example.com", null, 2, checkIn, checkOut, true, null
        );

        assertThrows(ReservationConflictException.class, () -> reservationService.createReservation(request));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void allowsBoundaryReservationWhenCheckOutEqualsCheckIn() {
        LocalDate checkIn = LocalDate.of(2027, 8, 14);
        LocalDate checkOut = LocalDate.of(2027, 8, 16);

        when(roomService.findById(1L)).thenReturn(standardRoom);
        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), isNull()
        )).thenReturn(false);
        when(guestService.findOrCreateByEmail("Ayşe Kaya", "ayse@example.com", null)).thenReturn(sampleGuest);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ayşe Kaya", "ayse@example.com", null, 2, checkIn, checkOut, true, null
        );

        Reservation created = reservationService.createReservation(request);
        assertEquals(ReservationStatus.CONFIRMED, created.getStatus());
        assertEquals(new BigDecimal("2000.00"), created.getTotalAmount());
    }

    @Test
    void rejectsReservationWhenGuestCountExceedsRoomCapacity() {
        when(roomService.findById(1L)).thenReturn(standardRoom);

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ayşe Kaya", "ayse@example.com", null, 3,
                LocalDate.of(2027, 9, 1), LocalDate.of(2027, 9, 3), true, null
        );

        assertThrows(BusinessRuleException.class, () -> reservationService.createReservation(request));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void allowsReservationWhenGuestCountEqualsRoomCapacity() {
        LocalDate checkIn = LocalDate.of(2027, 9, 5);
        LocalDate checkOut = LocalDate.of(2027, 9, 7);

        when(roomService.findById(1L)).thenReturn(standardRoom);
        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), isNull()
        )).thenReturn(false);
        when(guestService.findOrCreateByEmail("Ayşe Kaya", "ayse@example.com", null)).thenReturn(sampleGuest);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        var request = new ReservationDtos.ReservationRequest(
                1L, "Ayşe Kaya", "ayse@example.com", null, 2, checkIn, checkOut, false, null
        );

        Reservation created = reservationService.createReservation(request);
        assertEquals(2, created.getGuestCount());
        assertEquals(ReservationStatus.PENDING, created.getStatus());
    }

    @Test
    @SuppressWarnings("unchecked")
    void cancelledReservationDoesNotBlockSameRoomDates() {
        LocalDate checkIn = LocalDate.of(2027, 10, 1);
        LocalDate checkOut = LocalDate.of(2027, 10, 4);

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
        assertFalse(blocking.contains(ReservationStatus.PENDING));
    }

    @Test
    void confirmPendingReservationSucceedsWhenNoDateConflict() {
        LocalDate checkIn = LocalDate.of(2027, 10, 10);
        LocalDate checkOut = LocalDate.of(2027, 10, 12);
        Reservation pending = new Reservation();
        pending.setId(20L);
        pending.setRoom(standardRoom);
        pending.setCheckInDate(checkIn);
        pending.setCheckOutDate(checkOut);
        pending.setStatus(ReservationStatus.PENDING);

        when(reservationRepository.findWithRoomById(20L)).thenReturn(Optional.of(pending));
        when(reservationRepository.existsOverlappingReservation(
                eq(1L), eq(checkIn), eq(checkOut), any(), eq(20L)
        )).thenReturn(false);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Reservation confirmed = reservationService.confirmReservation(20L);
        assertEquals(ReservationStatus.CONFIRMED, confirmed.getStatus());
    }

    @Test
    void rejectsReservationWithInvalidDateOrder() {
        var request = new ReservationDtos.ReservationRequest(
                1L, "Ayşe Kaya", "ayse@example.com", null, 2,
                LocalDate.of(2027, 11, 5), LocalDate.of(2027, 11, 5), true, null
        );

        assertThrows(BusinessRuleException.class, () -> reservationService.createReservation(request));
        verify(reservationRepository, never()).save(any());
    }
}
