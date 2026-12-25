package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.enums.PricingRuleType;
import org.springframework.stereotype.Component;

@Component
public class LongStayPricingStrategy implements StayPricingStrategy {

    @Override
    public boolean supports(PricingRule rule) {
        return rule.getRuleType() == PricingRuleType.LONG_STAY;
    }

    @Override
    public boolean isApplicable(PricingRule rule, PricingModels.PricingContext context) {
        if (!PriceAdjustmentHelper.matchesRoomType(rule, context.room())) {
            return false;
        }
        return rule.getMinNights() != null && context.totalNights() >= rule.getMinNights();
    }
}
