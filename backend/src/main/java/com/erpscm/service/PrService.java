package com.erpscm.service;

import com.erpscm.audit.AuditAction;
import com.erpscm.audit.AuditService;
import com.erpscm.dto.pr.CreatePrLineRequest;
import com.erpscm.dto.pr.CreatePrRequest;
import com.erpscm.dto.pr.PrResponse;
import com.erpscm.entity.Item;
import com.erpscm.entity.PrStatus;
import com.erpscm.entity.PurchaseRequisition;
import com.erpscm.entity.PurchaseRequisitionLine;
import com.erpscm.entity.Uom;
import com.erpscm.entity.User;
import com.erpscm.exception.ApprovalLimitExceededException;
import com.erpscm.exception.InvalidStateTransitionException;
import com.erpscm.exception.ResourceNotFoundException;
import com.erpscm.mapper.PrMapper;
import com.erpscm.notification.NotificationService;
import com.erpscm.repository.ItemRepository;
import com.erpscm.repository.PurchaseRequisitionRepository;
import com.erpscm.repository.UomRepository;
import com.erpscm.repository.UserRepository;
import com.erpscm.specification.PurchaseRequisitionSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Purchase requisition workflow: DRAFT -> PENDING_APPROVAL -> APPROVED/REJECTED.
 * Every transition is a real state check (not a UI convention) and approval is
 * gated both by the PR_APPROVE permission AND the approver's personal
 * approval_limit, so a manager with authority to approve still cannot rubber
 * stamp a requisition above what they are personally trusted for.
 */
@Service
@RequiredArgsConstructor
public class PrService {

    private final PurchaseRequisitionRepository prRepository;
    private final ItemRepository itemRepository;
    private final UomRepository uomRepository;
    private final UserRepository userRepository;
    private final PrMapper prMapper;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Transactional
    @PreAuthorize("hasAuthority('PR_CREATE')")
    public PrResponse create(String requesterUsername, CreatePrRequest request) {
        User requester = userRepository.findByUsername(requesterUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + requesterUsername));

        PurchaseRequisition pr = new PurchaseRequisition();
        pr.setRequester(requester);
        pr.setJustification(request.justification());
        pr.setStatus(PrStatus.DRAFT);
        pr.setPrNumber("PR-PENDING-" + System.nanoTime());
        prRepository.saveAndFlush(pr);
        pr.setPrNumber(formatNumber("PR", pr.getId()));

        BigDecimal total = BigDecimal.ZERO;
        int lineNo = 1;
        for (CreatePrLineRequest lineReq : request.lines()) {
            Item item = itemRepository.findById(lineReq.itemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + lineReq.itemId()));
            Uom uom = uomRepository.findById(lineReq.uomId())
                    .orElseThrow(() -> new ResourceNotFoundException("UOM not found: " + lineReq.uomId()));

            PurchaseRequisitionLine line = new PurchaseRequisitionLine();
            line.setPurchaseRequisition(pr);
            line.setLineNumber(lineNo++);
            line.setItem(item);
            line.setQuantity(lineReq.quantity());
            line.setUom(uom);
            line.setUnitPrice(lineReq.unitPrice());
            BigDecimal lineAmount = lineReq.quantity().multiply(lineReq.unitPrice());
            line.setLineAmount(lineAmount);
            pr.getLines().add(line);
            total = total.add(lineAmount);
        }
        pr.setTotalAmount(total);
        // Flush now so the cascade-inserted lines get their IDENTITY-generated
        // ids populated before we map the response DTO - without this, the
        // inserts stay pending in the persistence context until transaction
        // commit (which happens after this method returns), and every
        // line.getId() below would still read as null.
        prRepository.flush();

        auditService.record("purchase_requisitions", pr.getId(), AuditAction.PR_CREATED, null, pr.getStatus());
        return prMapper.toResponse(pr);
    }

    @Transactional
    @PreAuthorize("hasAuthority('PR_CREATE')")
    public PrResponse submit(Long prId, String requesterUsername) {
        PurchaseRequisition pr = getOrThrow(prId);
        if (!pr.getRequester().getUsername().equals(requesterUsername)) {
            throw new org.springframework.security.access.AccessDeniedException("Only the requester can submit this PR");
        }
        if (pr.getStatus() != PrStatus.DRAFT) {
            throw new InvalidStateTransitionException("PR " + pr.getPrNumber() + " is " + pr.getStatus() + ", expected DRAFT");
        }
        PrStatus old = pr.getStatus();
        pr.setStatus(PrStatus.PENDING_APPROVAL);
        auditService.record("purchase_requisitions", pr.getId(), AuditAction.PR_SUBMITTED, old, pr.getStatus());
        return prMapper.toResponse(pr);
    }

    @Transactional
    @PreAuthorize("hasAuthority('PR_APPROVE')")
    public PrResponse approve(Long prId, String approverUsername) {
        PurchaseRequisition pr = getOrThrow(prId);
        if (pr.getStatus() != PrStatus.PENDING_APPROVAL) {
            throw new InvalidStateTransitionException("PR " + pr.getPrNumber() + " is " + pr.getStatus() + ", expected PENDING_APPROVAL");
        }
        User approver = userRepository.findByUsername(approverUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + approverUsername));

        if (pr.getTotalAmount().compareTo(approver.getApprovalLimit()) > 0) {
            throw new ApprovalLimitExceededException(
                    "PR total " + pr.getTotalAmount() + " exceeds " + approverUsername
                            + "'s approval limit of " + approver.getApprovalLimit());
        }

        PrStatus old = pr.getStatus();
        pr.setStatus(PrStatus.APPROVED);
        pr.setApprovedBy(approver);
        pr.setApprovedAt(java.time.OffsetDateTime.now());
        auditService.record("purchase_requisitions", pr.getId(), AuditAction.PR_APPROVED, old, pr.getStatus());
        notificationService.notifyUser(pr.getRequester().getId(), "PR approved",
                "Your requisition " + pr.getPrNumber() + " was approved by " + approverUsername);
        return prMapper.toResponse(pr);
    }

    @Transactional
    @PreAuthorize("hasAuthority('PR_APPROVE')")
    public PrResponse reject(Long prId, String approverUsername, String reason) {
        PurchaseRequisition pr = getOrThrow(prId);
        if (pr.getStatus() != PrStatus.PENDING_APPROVAL) {
            throw new InvalidStateTransitionException("PR " + pr.getPrNumber() + " is " + pr.getStatus() + ", expected PENDING_APPROVAL");
        }
        User approver = userRepository.findByUsername(approverUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + approverUsername));

        PrStatus old = pr.getStatus();
        pr.setStatus(PrStatus.REJECTED);
        pr.setApprovedBy(approver);
        pr.setApprovedAt(java.time.OffsetDateTime.now());
        pr.setRejectionReason(reason);
        auditService.record("purchase_requisitions", pr.getId(), AuditAction.PR_REJECTED, old, pr.getStatus());
        notificationService.notifyUser(pr.getRequester().getId(), "PR rejected",
                "Your requisition " + pr.getPrNumber() + " was rejected: " + reason);
        return prMapper.toResponse(pr);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PR_VIEW')")
    public PrResponse get(Long prId) {
        return prMapper.toResponse(getOrThrow(prId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PR_VIEW')")
    public List<PrResponse> list(PrStatus status) {
        var spec = PurchaseRequisitionSpecifications.hasStatus(status);
        return prRepository.findAll(spec).stream().map(prMapper::toResponse).toList();
    }

    private PurchaseRequisition getOrThrow(Long id) {
        return prRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase requisition not found: " + id));
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
