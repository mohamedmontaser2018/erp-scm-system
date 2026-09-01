package com.erpscm.dto.po;

import java.math.BigDecimal;

public record PoLineResponse(
        Long id,
        Integer lineNumber,
        Long itemId,
        String itemCode,
        BigDecimal orderedQuantity,
        BigDecimal receivedQuantity,
        String uomCode,
        BigDecimal unitPrice,
        BigDecimal lineAmount,
        String status
) {
}
