package com.staysync.service.pricing;

import com.staysync.domain.entity.Room;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class PricingModels {

    private PricingModels() {
    }

    public record PricingContext(
            Room room,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            LocalDate bookingDate,
            long totalNights
    ) {
    }

    public record NightlyPriceDetail(
            LocalDate date,
            BigDecimal basePrice,
            BigDecimal finalPrice,
            List<String> appliedRules
    ) {
    }

    public record PriceCalculationResult(
            BigDecimal baseSubtotal,
            BigDecimal nightlyTotal,
            BigDecimal totalAmount,
            long nights,
            List<NightlyPriceDetail> nightlyDetails,
            List<String> appliedStayRules,
            String summary
    ) {
    }
}
