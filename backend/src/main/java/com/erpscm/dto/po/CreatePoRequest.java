package com.erpscm.dto.po;

import jakarta.validation.constraints.NotNull;

public record CreatePoRequest(
        @NotNull Long sourcePrId,
        @NotNull Long supplierId,
        Long supplierSiteId,
        @NotNull Long warehouseId
) {
}
