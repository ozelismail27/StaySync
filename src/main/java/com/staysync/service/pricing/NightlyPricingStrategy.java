package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;

import java.time.LocalDate;

public interface NightlyPricingStrategy {

    boolean supports(PricingRule rule);

    boolean isApplicable(PricingRule rule, LocalDate night, PricingModels.PricingContext context);
}
