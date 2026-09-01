package com.erpscm.dto.po;

import java.math.BigDecimal;
import java.util.List;

public record PoResponse(
        Long id,
        String poNumber,
        Long sourcePrId,
        Long supplierId,
        String supplierName,
        Long warehouseId,
        String warehouseCode,
        BigDecimal totalAmount,
        String status,
        Long version,
        List<PoLineResponse> lines
) {
}
