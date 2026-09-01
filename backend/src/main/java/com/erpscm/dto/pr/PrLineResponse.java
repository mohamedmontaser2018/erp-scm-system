package com.erpscm.dto.pr;

import java.math.BigDecimal;

public record PrLineResponse(
        Long id,
        Integer lineNumber,
        Long itemId,
        String itemCode,
        BigDecimal quantity,
        String uomCode,
        BigDecimal unitPrice,
        BigDecimal lineAmount
) {
}
