package com.erpscm.mapper;

import com.erpscm.dto.receipt.ReceiptResponse;
import com.erpscm.entity.Receipt;
import com.erpscm.entity.ReceiptLine;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReceiptMapper {

    public ReceiptResponse toResponse(Receipt receipt) {
        List<ReceiptResponse.ReceiptLineResponse> lines = receipt.getLines().stream()
                .map(this::toLineResponse).toList();
        return new ReceiptResponse(
                receipt.getId(),
                receipt.getReceiptNumber(),
                receipt.getPurchaseOrder().getId(),
                receipt.getPurchaseOrder().getPoNumber(),
                receipt.getReceivedBy().getId(),
                receipt.getReceivedAt(),
                receipt.getStatus(),
                lines
        );
    }

    private ReceiptResponse.ReceiptLineResponse toLineResponse(ReceiptLine line) {
        return new ReceiptResponse.ReceiptLineResponse(
                line.getId(),
                line.getPurchaseOrderLine().getId(),
                line.getItem().getId(),
                line.getItem().getItemCode(),
                line.getQuantityReceived(),
                line.getSubinventory().getSubCode(),
                line.getLocator().getLocatorCode()
        );
    }
}
