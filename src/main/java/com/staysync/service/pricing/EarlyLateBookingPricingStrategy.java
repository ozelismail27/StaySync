package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.enums.PricingRuleType;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

@Component
public class EarlyLateBookingPricingStrategy implements StayPricingStrategy {

    @Override
    public boolean supports(PricingRule rule) {
        return rule.getRuleType() == PricingRuleType.EARLY_LATE_BOOKING;
    }

    @Override
    public boolean isApplicable(PricingRule rule, PricingModels.PricingContext context) {
        if (!PriceAdjustmentHelper.matchesRoomType(rule, context.room())) {
            return false;
        }
        long daysBeforeCheckIn = ChronoUnit.DAYS.between(context.bookingDate(), context.checkInDate());
        boolean minOk = rule.getMinDaysBeforeCheckIn() == null || daysBeforeCheckIn >= rule.getMinDaysBeforeCheckIn();
        boolean maxOk = rule.getMaxDaysBeforeCheckIn() == null || daysBeforeCheckIn <= rule.getMaxDaysBeforeCheckIn();
        return minOk && maxOk && (rule.getMinDaysBeforeCheckIn() != null || rule.getMaxDaysBeforeCheckIn() != null);
    }
}
