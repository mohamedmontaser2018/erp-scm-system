package com.erpscm.mapper;

import com.erpscm.dto.pr.PrLineResponse;
import com.erpscm.dto.pr.PrResponse;
import com.erpscm.entity.PurchaseRequisition;
import com.erpscm.entity.PurchaseRequisitionLine;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PrMapper {

    public PrResponse toResponse(PurchaseRequisition pr) {
        List<PrLineResponse> lines = pr.getLines().stream().map(this::toLineResponse).toList();
        return new PrResponse(
                pr.getId(),
                pr.getPrNumber(),
                pr.getRequester().getId(),
                pr.getRequester().getUsername(),
                pr.getJustification(),
                pr.getTotalAmount(),
                pr.getStatus().name(),
                pr.getApprovedBy() != null ? pr.getApprovedBy().getId() : null,
                pr.getApprovedAt(),
                pr.getRejectionReason(),
                pr.getVersion(),
                lines
        );
    }

    public PrLineResponse toLineResponse(PurchaseRequisitionLine line) {
        return new PrLineResponse(
                line.getId(),
                line.getLineNumber(),
                line.getItem().getId(),
                line.getItem().getItemCode(),
                line.getQuantity(),
                line.getUom().getCode(),
                line.getUnitPrice(),
                line.getLineAmount()
        );
    }
}
