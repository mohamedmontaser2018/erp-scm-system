package com.erpscm.dto.receipt;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ReceiptLineRequest(
        @NotNull Long poLineId,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal quantityReceived,
        @NotNull Long subinventoryId,
        @NotNull Long locatorId
) {
}
