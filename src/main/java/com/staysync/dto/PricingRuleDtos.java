package com.staysync.dto;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.enums.AdjustmentType;
import com.staysync.domain.enums.PricingRuleType;
import com.staysync.domain.enums.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class PricingRuleDtos {

    private PricingRuleDtos() {
    }

    public record PricingRuleRequest(
            @NotBlank(message = "Rule name is required")
            String name,

            @NotNull(message = "Rule type is required")
            PricingRuleType ruleType,

            @NotNull(message = "Adjustment type is required")
            AdjustmentType adjustmentType,

            @NotNull(message = "Adjustment value is required")
            BigDecimal adjustmentValue,

            RoomType roomType,
            LocalDate startDate,
            LocalDate endDate,
            Integer minNights,
            Integer minDaysBeforeCheckIn,
            Integer maxDaysBeforeCheckIn,
            Integer priority,
            Boolean active,
            String description
    ) {
    }

    public record PricingRuleResponse(
            Long id,
            String name,
            PricingRuleType ruleType,
            AdjustmentType adjustmentType,
            BigDecimal adjustmentValue,
            RoomType roomType,
            LocalDate startDate,
            LocalDate endDate,
            Integer minNights,
            Integer minDaysBeforeCheckIn,
            Integer maxDaysBeforeCheckIn,
            Integer priority,
            boolean active,
            String description
    ) {
        public static PricingRuleResponse from(PricingRule rule) {
            return new PricingRuleResponse(
                    rule.getId(),
                    rule.getName(),
                    rule.getRuleType(),
                    rule.getAdjustmentType(),
                    rule.getAdjustmentValue(),
                    rule.getRoomType(),
                    rule.getStartDate(),
                    rule.getEndDate(),
                    rule.getMinNights(),
                    rule.getMinDaysBeforeCheckIn(),
                    rule.getMaxDaysBeforeCheckIn(),
                    rule.getPriority(),
                    rule.isActive(),
                    rule.getDescription()
            );
        }
    }
}
