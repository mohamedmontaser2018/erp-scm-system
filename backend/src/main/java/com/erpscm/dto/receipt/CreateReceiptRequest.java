package com.erpscm.dto.receipt;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateReceiptRequest(
        @NotNull Long purchaseOrderId,
        @NotEmpty @Valid List<ReceiptLineRequest> lines
) {
}
