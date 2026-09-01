package com.erpscm.mapper;

import com.erpscm.dto.po.PoLineResponse;
import com.erpscm.dto.po.PoResponse;
import com.erpscm.entity.PurchaseOrder;
import com.erpscm.entity.PurchaseOrderLine;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PoMapper {

    public PoResponse toResponse(PurchaseOrder po) {
        List<PoLineResponse> lines = po.getLines().stream().map(this::toLineResponse).toList();
        return new PoResponse(
                po.getId(),
                po.getPoNumber(),
                po.getSourcePr().getId(),
                po.getSupplier().getId(),
                po.getSupplier().getName(),
                po.getWarehouse().getId(),
                po.getWarehouse().getWarehouseCode(),
                po.getTotalAmount(),
                po.getStatus().name(),
                po.getVersion(),
                lines
        );
    }

    public PoLineResponse toLineResponse(PurchaseOrderLine line) {
        return new PoLineResponse(
                line.getId(),
                line.getLineNumber(),
                line.getItem().getId(),
                line.getItem().getItemCode(),
                line.getOrderedQuantity(),
                line.getReceivedQuantity(),
                line.getUom().getCode(),
                line.getUnitPrice(),
                line.getLineAmount(),
                line.getStatus()
        );
    }
}
