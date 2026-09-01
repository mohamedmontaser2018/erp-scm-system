package com.erpscm.reporting;

import java.math.BigDecimal;

public record OnhandSummaryDto(
        Long itemId,
        String itemCode,
        String warehouseCode,
        String subCode,
        String locatorCode,
        BigDecimal quantity
) {
}
