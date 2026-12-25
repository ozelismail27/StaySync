package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;

public interface StayPricingStrategy {

    boolean supports(PricingRule rule);

    boolean isApplicable(PricingRule rule, PricingModels.PricingContext context);
}
