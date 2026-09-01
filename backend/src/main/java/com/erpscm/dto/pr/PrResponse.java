package com.erpscm.dto.pr;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PrResponse(
        Long id,
        String prNumber,
        Long requesterId,
        String requesterUsername,
        String justification,
        BigDecimal totalAmount,
        String status,
        Long approvedById,
        OffsetDateTime approvedAt,
        String rejectionReason,
        Long version,
        List<PrLineResponse> lines
) {
}
