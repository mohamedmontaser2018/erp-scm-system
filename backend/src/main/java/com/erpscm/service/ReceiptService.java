package com.erpscm.service;

import com.erpscm.audit.AuditAction;
import com.erpscm.audit.AuditService;
import com.erpscm.dto.receipt.CreateReceiptRequest;
import com.erpscm.dto.receipt.ReceiptLineRequest;
import com.erpscm.dto.receipt.ReceiptResponse;
import com.erpscm.entity.InventoryTransaction;
import com.erpscm.entity.InventoryTransactionType;
import com.erpscm.entity.Locator;
import com.erpscm.entity.PoStatus;
import com.erpscm.entity.PurchaseOrder;
import com.erpscm.entity.PurchaseOrderLine;
import com.erpscm.entity.Receipt;
import com.erpscm.entity.ReceiptLine;
import com.erpscm.entity.Subinventory;
import com.erpscm.entity.User;
import com.erpscm.exception.InvalidStateTransitionException;
import com.erpscm.exception.OverReceiptException;
import com.erpscm.exception.ResourceNotFoundException;
import com.erpscm.integration.ExternalErpClient;
import com.erpscm.mapper.ReceiptMapper;
import com.erpscm.repository.InventoryTransactionRepository;
import com.erpscm.repository.LocatorRepository;
import com.erpscm.repository.OnhandQuantityRepository;
import com.erpscm.repository.PurchaseOrderLineRepository;
import com.erpscm.repository.PurchaseOrderRepository;
import com.erpscm.repository.ReceiptLineRepository;
import com.erpscm.repository.ReceiptRepository;
import com.erpscm.repository.SubinventoryRepository;
import com.erpscm.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * THE CENTERPIECE: PO receipt posting -> atomic on-hand update, with a hard
 * over-receipt guard.
 *
 * For each receipt line, in one transaction:
 *   1. Atomically increment purchase_order_lines.received_quantity via a
 *      guarded UPDATE ... WHERE received_quantity + :qty <= ordered_quantity.
 *      If the WHERE clause fails to match (0 rows updated), the line would
 *      have been over-received and we abort with OverReceiptException. Two
 *      concurrent postings against the same line's remaining balance cannot
 *      both succeed if only one has quantity remaining, because the second
 *      transaction's UPDATE blocks on the row lock held by the first and,
 *      once it proceeds, re-evaluates the WHERE clause against the value the
 *      first transaction just committed.
 *   2. Insert a receipt_lines row (the receiving record).
 *   3. Insert an inventory_transactions row (immutable movement audit trail).
 *   4. Atomically upsert onhand_quantities via
 *      INSERT ... ON CONFLICT (item_id, subinventory_id, locator_id)
 *      DO UPDATE SET quantity = quantity + EXCLUDED.quantity, so concurrent
 *      receipts against the same item/location are both durably reflected.
 *
 * If any line in the request would over-receive, the whole receipt rolls
 * back (@Transactional) — a receipt is posted atomically or not at all.
 */
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final PurchaseOrderRepository poRepository;
    private final PurchaseOrderLineRepository poLineRepository;
    private final ReceiptRepository receiptRepository;
    private final ReceiptLineRepository receiptLineRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final OnhandQuantityRepository onhandQuantityRepository;
    private final SubinventoryRepository subinventoryRepository;
    private final LocatorRepository locatorRepository;
    private final UserRepository userRepository;
    private final ReceiptMapper receiptMapper;
    private final AuditService auditService;
    private final ExternalErpClient externalErpClient;

    @Transactional
    @PreAuthorize("hasAuthority('RECEIPT_CREATE')")
    public ReceiptResponse postReceipt(CreateReceiptRequest request, String receivedByUsername) {
        PurchaseOrder po = poRepository.findById(request.purchaseOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + request.purchaseOrderId()));

        if (po.getStatus() == PoStatus.CLOSED) {
            throw new InvalidStateTransitionException("Purchase order " + po.getPoNumber() + " is already CLOSED");
        }

        User receivedBy = userRepository.findByUsername(receivedByUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + receivedByUsername));

        Receipt receipt = new Receipt();
        receipt.setPurchaseOrder(po);
        receipt.setReceivedBy(receivedBy);
        receipt.setReceiptNumber("RCPT-PENDING-" + System.nanoTime());
        receiptRepository.saveAndFlush(receipt);
        receipt.setReceiptNumber(formatNumber("RCPT", receipt.getId()));
        receiptRepository.saveAndFlush(receipt);

        for (ReceiptLineRequest lineReq : request.lines()) {
            postLine(po, receipt, lineReq);
        }

        boolean fullyReceived = poLineRepository.isFullyReceived(po.getId());
        boolean anyReceived = poLineRepository.hasAnyReceived(po.getId());
        po.setStatus(fullyReceived ? PoStatus.CLOSED : (anyReceived ? PoStatus.PARTIALLY_RECEIVED : PoStatus.OPEN));

        auditService.record("receipts", receipt.getId(), AuditAction.RECEIPT_POSTED, null, receipt.getReceiptNumber());
        externalErpClient.pushReceiptPosted(receipt.getId(), receipt.getReceiptNumber());

        Receipt reloaded = receiptRepository.findById(receipt.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Receipt vanished mid-transaction: " + receipt.getId()));
        return receiptMapper.toResponse(reloaded);
    }

    private void postLine(PurchaseOrder po, Receipt receipt, ReceiptLineRequest lineReq) {
        PurchaseOrderLine poLine = poLineRepository.findById(lineReq.poLineId())
                .orElseThrow(() -> new ResourceNotFoundException("PO line not found: " + lineReq.poLineId()));
        if (!poLine.getPurchaseOrder().getId().equals(po.getId())) {
            throw new IllegalArgumentException("PO line " + poLine.getId() + " does not belong to PO " + po.getId());
        }

        Subinventory subinventory = subinventoryRepository.findById(lineReq.subinventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Subinventory not found: " + lineReq.subinventoryId()));
        Locator locator = locatorRepository.findById(lineReq.locatorId())
                .orElseThrow(() -> new ResourceNotFoundException("Locator not found: " + lineReq.locatorId()));

        // Step 1: the atomic, guarded over-receipt check-and-increment.
        int updated = poLineRepository.tryIncrementReceivedQuantity(poLine.getId(), lineReq.quantityReceived());
        if (updated == 0) {
            throw new OverReceiptException(
                    "Receiving " + lineReq.quantityReceived() + " on PO line " + poLine.getId()
                            + " would exceed the ordered quantity of " + poLine.getOrderedQuantity()
                            + " (already received so far leaves less remaining than requested)");
        }

        // Step 2: the receiving record.
        ReceiptLine receiptLine = new ReceiptLine();
        receiptLine.setReceipt(receipt);
        receiptLine.setPurchaseOrderLine(poLine);
        receiptLine.setItem(poLine.getItem());
        receiptLine.setQuantityReceived(lineReq.quantityReceived());
        receiptLine.setSubinventory(subinventory);
        receiptLine.setLocator(locator);
        receiptLineRepository.saveAndFlush(receiptLine);
        // Keep the in-memory side of the bidirectional association in sync.
        // receipt.getLines() was initialized empty when the (brand-new)
        // Receipt was first persisted, and Hibernate treats a new entity's
        // collection as already fully known - it won't re-query it just
        // because a child row was inserted through a different repository.
        // Without this, the response DTO built from `receipt` below would
        // report zero lines even though the receiving itself succeeded.
        receipt.getLines().add(receiptLine);

        // Step 3: immutable movement audit trail.
        InventoryTransaction txn = new InventoryTransaction();
        txn.setItem(poLine.getItem());
        txn.setWarehouse(po.getWarehouse());
        txn.setSubinventory(subinventory);
        txn.setLocator(locator);
        txn.setTransactionType(InventoryTransactionType.RECEIPT);
        txn.setQuantity(lineReq.quantityReceived());
        txn.setSourceType("RECEIPT_LINE");
        txn.setSourceId(receiptLine.getId());
        inventoryTransactionRepository.save(txn);

        // Step 4: atomic on-hand upsert.
        onhandQuantityRepository.upsertIncrement(
                poLine.getItem().getId(),
                po.getWarehouse().getId(),
                subinventory.getId(),
                locator.getId(),
                lineReq.quantityReceived());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('RECEIPT_VIEW')")
    public List<ReceiptResponse> listByPurchaseOrder(Long poId) {
        return receiptRepository.findByPurchaseOrderId(poId).stream().map(receiptMapper::toResponse).toList();
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
