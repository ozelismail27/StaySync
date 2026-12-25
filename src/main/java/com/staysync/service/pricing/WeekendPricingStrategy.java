package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.enums.PricingRuleType;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;

@Component
public class WeekendPricingStrategy implements NightlyPricingStrategy {

    @Override
    public boolean supports(PricingRule rule) {
        return rule.getRuleType() == PricingRuleType.WEEKEND;
    }

    @Override
    public boolean isApplicable(PricingRule rule, LocalDate night, PricingModels.PricingContext context) {
        if (!PriceAdjustmentHelper.matchesRoomType(rule, context.room())) {
            return false;
        }
        DayOfWeek day = night.getDayOfWeek();
        return day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY;
    }
}
