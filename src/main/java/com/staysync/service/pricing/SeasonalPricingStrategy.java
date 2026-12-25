package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.enums.PricingRuleType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class SeasonalPricingStrategy implements NightlyPricingStrategy {

    @Override
    public boolean supports(PricingRule rule) {
        return rule.getRuleType() == PricingRuleType.SEASONAL;
    }

    @Override
    public boolean isApplicable(PricingRule rule, LocalDate night, PricingModels.PricingContext context) {
        if (!PriceAdjustmentHelper.matchesRoomType(rule, context.room())) {
            return false;
        }
        if (rule.getStartDate() == null || rule.getEndDate() == null) {
            return false;
        }
        return !night.isBefore(rule.getStartDate()) && !night.isAfter(rule.getEndDate());
    }
}
