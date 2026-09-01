package com.erpscm.dto.pr;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreatePrLineRequest(
        @NotNull Long itemId,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
        @NotNull Long uomId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal unitPrice
) {
}
