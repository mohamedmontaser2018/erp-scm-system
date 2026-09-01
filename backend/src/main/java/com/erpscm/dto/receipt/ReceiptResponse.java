package com.erpscm.dto.receipt;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record ReceiptResponse(
        Long id,
        String receiptNumber,
        Long purchaseOrderId,
        String poNumber,
        Long receivedById,
        OffsetDateTime receivedAt,
        String status,
        List<ReceiptLineResponse> lines
) {
    public record ReceiptLineResponse(
            Long id,
            Long poLineId,
            Long itemId,
            String itemCode,
            BigDecimal quantityReceived,
            String subCode,
            String locatorCode
    ) {
    }
}
