package com.erpscm.service;

import com.erpscm.audit.AuditAction;
import com.erpscm.audit.AuditService;
import com.erpscm.dto.po.CreatePoRequest;
import com.erpscm.dto.po.PoResponse;
import com.erpscm.entity.PoStatus;
import com.erpscm.entity.PrStatus;
import com.erpscm.entity.PurchaseOrder;
import com.erpscm.entity.PurchaseOrderLine;
import com.erpscm.entity.PurchaseRequisition;
import com.erpscm.entity.PurchaseRequisitionLine;
import com.erpscm.entity.Supplier;
import com.erpscm.entity.SupplierSite;
import com.erpscm.entity.Warehouse;
import com.erpscm.exception.InvalidStateTransitionException;
import com.erpscm.exception.ResourceNotFoundException;
import com.erpscm.mapper.PoMapper;
import com.erpscm.repository.PurchaseOrderRepository;
import com.erpscm.repository.PurchaseRequisitionRepository;
import com.erpscm.repository.SupplierRepository;
import com.erpscm.repository.SupplierSiteRepository;
import com.erpscm.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * PR -> PO conversion. A purchase order can only ever be created FROM an
 * approved requisition — this is enforced here as a real state check, not a
 * UI convention, and a PR can only ever back one PO (existsBySourcePrId).
 */
@Service
@RequiredArgsConstructor
public class PoService {

    private final PurchaseRequisitionRepository prRepository;
    private final PurchaseOrderRepository poRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierSiteRepository supplierSiteRepository;
    private final WarehouseRepository warehouseRepository;
    private final PoMapper poMapper;
    private final AuditService auditService;

    @Transactional
    @PreAuthorize("hasAuthority('PO_CREATE')")
    public PoResponse createFromApprovedPr(CreatePoRequest request) {
        PurchaseRequisition pr = prRepository.findById(request.sourcePrId())
                .orElseThrow(() -> new ResourceNotFoundException("Purchase requisition not found: " + request.sourcePrId()));

        if (pr.getStatus() != PrStatus.APPROVED) {
            throw new InvalidStateTransitionException(
                    "Cannot create a PO from PR " + pr.getPrNumber() + " because it is " + pr.getStatus() + ", not APPROVED");
        }
        if (poRepository.existsBySourcePrId(pr.getId())) {
            throw new InvalidStateTransitionException("A purchase order already exists for PR " + pr.getPrNumber());
        }

        Supplier supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + request.supplierId()));
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + request.warehouseId()));
        SupplierSite supplierSite = null;
        if (request.supplierSiteId() != null) {
            supplierSite = supplierSiteRepository.findById(request.supplierSiteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier site not found: " + request.supplierSiteId()));
        }

        PurchaseOrder po = new PurchaseOrder();
        po.setSourcePr(pr);
        po.setSupplier(supplier);
        po.setSupplierSite(supplierSite);
        po.setWarehouse(warehouse);
        po.setStatus(PoStatus.OPEN);
        po.setPoNumber("PO-PENDING-" + System.nanoTime());
        poRepository.saveAndFlush(po);
        po.setPoNumber(formatNumber("PO", po.getId()));

        BigDecimal total = BigDecimal.ZERO;
        int lineNo = 1;
        List<PurchaseRequisitionLine> prLines = pr.getLines();
        for (PurchaseRequisitionLine prLine : prLines) {
            PurchaseOrderLine poLine = new PurchaseOrderLine();
            poLine.setPurchaseOrder(po);
            poLine.setLineNumber(lineNo++);
            poLine.setSourcePrLine(prLine);
            poLine.setItem(prLine.getItem());
            poLine.setOrderedQuantity(prLine.getQuantity());
            poLine.setUom(prLine.getUom());
            poLine.setUnitPrice(prLine.getUnitPrice());
            poLine.setLineAmount(prLine.getLineAmount());
            po.getLines().add(poLine);
            total = total.add(prLine.getLineAmount());
        }
        po.setTotalAmount(total);
        // Same reasoning as PrService.create(): flush now so the cascade-inserted
        // PO lines have their generated ids before we map the response DTO.
        poRepository.flush();

        auditService.record("purchase_orders", po.getId(), AuditAction.PO_CREATED, null, po.getStatus());
        return poMapper.toResponse(po);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PO_VIEW')")
    public PoResponse get(Long poId) {
        return poMapper.toResponse(getOrThrow(poId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PO_VIEW')")
    public List<PoResponse> list() {
        return poRepository.findAll().stream().map(poMapper::toResponse).toList();
    }

    PurchaseOrder getOrThrow(Long id) {
        return poRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + id));
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
