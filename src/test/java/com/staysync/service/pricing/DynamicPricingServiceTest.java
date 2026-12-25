package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.AdjustmentType;
import com.staysync.domain.enums.PricingRuleType;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.PricingRuleRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DynamicPricingServiceTest {

    @Mock
    private PricingRuleRepository pricingRuleRepository;

    private DynamicPricingService dynamicPricingService;
    private Room standardRoom;

    @BeforeEach
    void setUp() {
        dynamicPricingService = new DynamicPricingService(
                pricingRuleRepository,
                List.of(new SeasonalPricingStrategy(), new WeekendPricingStrategy()),
                List.of(new LongStayPricingStrategy(), new EarlyLateBookingPricingStrategy())
        );
        standardRoom = new Room("101", RoomType.STANDARD, new BigDecimal("1000.00"), 2, RoomStatus.AVAILABLE, 1, "Standard");
    }

    @Test
    void calculatesBasePriceWhenNoRulesActive() {
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of());

        // Mon 2026-06-01 to Thu 2026-06-04 (3 nights)
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 4)
        );

        assertEquals(3L, result.nights());
        assertEquals(new BigDecimal("3000.00"), result.totalAmount());
    }

    @Test
    void appliesWeekendSurgeOnlyOnFridayAndSaturdayNights() {
        PricingRule weekendRule = new PricingRule();
        weekendRule.setName("Weekend +20%");
        weekendRule.setRuleType(PricingRuleType.WEEKEND);
        weekendRule.setAdjustmentType(AdjustmentType.PERCENTAGE);
        weekendRule.setAdjustmentValue(new BigDecimal("20.00"));
        weekendRule.setActive(true);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(weekendRule));

        // Thu 2026-06-04 (1000), Fri 2026-06-05 (1200), Sat 2026-06-06 (1200), Sun 2026-06-07 (1000)
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2026, 6, 4),
                LocalDate.of(2026, 6, 8)
        );

        assertEquals(4L, result.nights());
        assertEquals(new BigDecimal("4400.00"), result.totalAmount());
    }

    @Test
    void appliesSeasonalMultiplierAcrossSeasonTransitionRange() {
        PricingRule summerRule = new PricingRule();
        summerRule.setName("Summer 1.5x");
        summerRule.setRuleType(PricingRuleType.SEASONAL);
        summerRule.setAdjustmentType(AdjustmentType.MULTIPLIER);
        summerRule.setAdjustmentValue(new BigDecimal("1.50"));
        summerRule.setStartDate(LocalDate.of(2026, 7, 1));
        summerRule.setEndDate(LocalDate.of(2026, 7, 31));
        summerRule.setActive(true);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(summerRule));

        // Jun 29 (1000), Jun 30 (1000), Jul 1 (1500), Jul 2 (1500) -> 5000.00
        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2026, 6, 29),
                LocalDate.of(2026, 7, 3)
        );

        assertEquals(4L, result.nights());
        assertEquals(new BigDecimal("5000.00"), result.totalAmount());
    }

    @Test
    void appliesLongStayDiscountWhenNightsMeetMinimum() {
        PricingRule longStay = new PricingRule();
        longStay.setName("5+ Nights -10%");
        longStay.setRuleType(PricingRuleType.LONG_STAY);
        longStay.setAdjustmentType(AdjustmentType.PERCENTAGE);
        longStay.setAdjustmentValue(new BigDecimal("-10.00"));
        longStay.setMinNights(5);
        longStay.setActive(true);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(longStay));

        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 6)
        );

        assertEquals(5L, result.nights());
        assertEquals(new BigDecimal("4500.00"), result.totalAmount());
    }

    @Test
    void ignoresRuleTargetedToDifferentRoomType() {
        PricingRule suiteOnlyRule = new PricingRule();
        suiteOnlyRule.setName("Suite Surcharge");
        suiteOnlyRule.setRuleType(PricingRuleType.SEASONAL);
        suiteOnlyRule.setRoomType(RoomType.SUITE);
        suiteOnlyRule.setAdjustmentType(AdjustmentType.MULTIPLIER);
        suiteOnlyRule.setAdjustmentValue(new BigDecimal("2.00"));
        suiteOnlyRule.setStartDate(LocalDate.of(2026, 6, 1));
        suiteOnlyRule.setEndDate(LocalDate.of(2026, 6, 10));
        suiteOnlyRule.setActive(true);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(suiteOnlyRule));

        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 3)
        );

        assertEquals(new BigDecimal("2000.00"), result.totalAmount());
    }

    @Test
    void clampsNegativeNightlyPriceToZeroWhenFixedDiscountExceedsBase() {
        PricingRule hugeDiscount = new PricingRule();
        hugeDiscount.setName("Promo -1500");
        hugeDiscount.setRuleType(PricingRuleType.SEASONAL);
        hugeDiscount.setAdjustmentType(AdjustmentType.FIXED_AMOUNT);
        hugeDiscount.setAdjustmentValue(new BigDecimal("-1500.00"));
        hugeDiscount.setStartDate(LocalDate.of(2026, 6, 1));
        hugeDiscount.setEndDate(LocalDate.of(2026, 6, 5));
        hugeDiscount.setActive(true);
        when(pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(hugeDiscount));

        var result = dynamicPricingService.calculatePrice(
                standardRoom,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 3)
        );

        assertEquals(new BigDecimal("0.00"), result.totalAmount());
    }

    @Test
    void throwsExceptionForInvalidDateRange() {
        LocalDate date = LocalDate.of(2026, 6, 10);
        assertThrows(BusinessRuleException.class,
                () -> dynamicPricingService.calculatePrice(standardRoom, date, date));
        assertThrows(BusinessRuleException.class,
                () -> dynamicPricingService.calculatePrice(standardRoom, date, date.minusDays(1)));
    }
}
