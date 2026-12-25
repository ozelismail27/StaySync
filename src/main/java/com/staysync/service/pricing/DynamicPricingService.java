package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.entity.Room;
import com.staysync.exception.BusinessRuleException;
import com.staysync.repository.PricingRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class DynamicPricingService {

    private final PricingRuleRepository pricingRuleRepository;
    private final List<NightlyPricingStrategy> nightlyStrategies;
    private final List<StayPricingStrategy> stayStrategies;

    public DynamicPricingService(
            PricingRuleRepository pricingRuleRepository,
            List<NightlyPricingStrategy> nightlyStrategies,
            List<StayPricingStrategy> stayStrategies
    ) {
        this.pricingRuleRepository = pricingRuleRepository;
        this.nightlyStrategies = nightlyStrategies;
        this.stayStrategies = stayStrategies;
    }

    @Transactional(readOnly = true)
    public PricingModels.PriceCalculationResult calculatePrice(Room room, LocalDate checkInDate, LocalDate checkOutDate) {
        return calculatePrice(room, checkInDate, checkOutDate, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public PricingModels.PriceCalculationResult calculatePrice(
            Room room,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            LocalDate bookingDate
    ) {
        if (checkInDate == null || checkOutDate == null || !checkOutDate.isAfter(checkInDate)) {
            throw new BusinessRuleException("Check-out date must be after check-in date.");
        }

        long totalNights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
        PricingModels.PricingContext context = new PricingModels.PricingContext(
                room, checkInDate, checkOutDate, bookingDate, totalNights
        );

        List<PricingRule> activeRules = pricingRuleRepository.findByActiveTrueOrderByPriorityAscIdAsc();
        List<PricingModels.NightlyPriceDetail> nightlyDetails = new ArrayList<>();
        BigDecimal nightlyTotal = BigDecimal.ZERO;
        BigDecimal basePrice = room.getBasePrice().setScale(2, RoundingMode.HALF_UP);
        Set<String> allAppliedRules = new LinkedHashSet<>();

        LocalDate currentNight = checkInDate;
        while (currentNight.isBefore(checkOutDate)) {
            BigDecimal nightPrice = basePrice;
            List<String> appliedForNight = new ArrayList<>();

            for (PricingRule rule : activeRules) {
                if (isNightlyApplicable(rule, currentNight, context)) {
                    nightPrice = PriceAdjustmentHelper.applyAdjustment(nightPrice, rule);
                    appliedForNight.add(rule.getName());
                    allAppliedRules.add(rule.getName());
                }
            }

            nightlyDetails.add(new PricingModels.NightlyPriceDetail(
                    currentNight,
                    basePrice,
                    nightPrice,
                    appliedForNight
            ));
            nightlyTotal = nightlyTotal.add(nightPrice);
            currentNight = currentNight.plusDays(1);
        }

        BigDecimal finalTotal = nightlyTotal.setScale(2, RoundingMode.HALF_UP);
        List<String> appliedStayRules = new ArrayList<>();
        for (PricingRule rule : activeRules) {
            if (isStayApplicable(rule, context)) {
                finalTotal = PriceAdjustmentHelper.applyAdjustment(finalTotal, rule);
                appliedStayRules.add(rule.getName());
                allAppliedRules.add(rule.getName());
            }
        }

        BigDecimal baseSubtotal = basePrice.multiply(BigDecimal.valueOf(totalNights)).setScale(2, RoundingMode.HALF_UP);
        String summary = buildSummary(totalNights, baseSubtotal, finalTotal, allAppliedRules);

        return new PricingModels.PriceCalculationResult(
                baseSubtotal,
                nightlyTotal.setScale(2, RoundingMode.HALF_UP),
                finalTotal,
                totalNights,
                nightlyDetails,
                appliedStayRules,
                summary
        );
    }

    private boolean isNightlyApplicable(PricingRule rule, LocalDate night, PricingModels.PricingContext context) {
        for (NightlyPricingStrategy strategy : nightlyStrategies) {
            if (strategy.supports(rule) && strategy.isApplicable(rule, night, context)) {
                return true;
            }
        }
        return false;
    }

    private boolean isStayApplicable(PricingRule rule, PricingModels.PricingContext context) {
        for (StayPricingStrategy strategy : stayStrategies) {
            if (strategy.supports(rule) && strategy.isApplicable(rule, context)) {
                return true;
            }
        }
        return false;
    }

    private String buildSummary(long nights, BigDecimal baseSubtotal, BigDecimal finalTotal, Set<String> rules) {
        String rulesText = rules.isEmpty() ? "Base rate only" : String.join(", ", rules);
        return String.format("%d night(s) | Base: %s | Final: %s | Rules: %s",
                nights, baseSubtotal.toPlainString(), finalTotal.toPlainString(), rulesText);
    }
}
