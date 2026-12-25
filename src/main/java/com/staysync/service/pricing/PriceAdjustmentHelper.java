package com.staysync.service.pricing;

import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.entity.Room;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PriceAdjustmentHelper {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private PriceAdjustmentHelper() {
    }

    public static boolean matchesRoomType(PricingRule rule, Room room) {
        return rule.getRoomType() == null || rule.getRoomType() == room.getRoomType();
    }

    public static BigDecimal applyAdjustment(BigDecimal amount, PricingRule rule) {
        BigDecimal adjusted = switch (rule.getAdjustmentType()) {
            case MULTIPLIER -> amount.multiply(rule.getAdjustmentValue());
            case PERCENTAGE -> amount.multiply(
                    BigDecimal.ONE.add(rule.getAdjustmentValue().divide(ONE_HUNDRED, 6, RoundingMode.HALF_UP))
            );
            case FIXED_AMOUNT -> amount.add(rule.getAdjustmentValue());
        };
        return adjusted.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
