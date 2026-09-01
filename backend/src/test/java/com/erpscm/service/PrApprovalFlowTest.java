package com.erpscm.service;

import com.erpscm.AbstractIntegrationTest;
import com.erpscm.audit.AuditAction;
import com.erpscm.dto.pr.CreatePrLineRequest;
import com.erpscm.dto.pr.CreatePrRequest;
import com.erpscm.dto.pr.PrResponse;
import com.erpscm.entity.AuditLog;
import com.erpscm.entity.Item;
import com.erpscm.entity.PrStatus;
import com.erpscm.entity.Uom;
import com.erpscm.exception.ApprovalLimitExceededException;
import com.erpscm.exception.InvalidStateTransitionException;
import com.erpscm.repository.AuditLogRepository;
import com.erpscm.repository.ItemRepository;
import com.erpscm.repository.UomRepository;
import com.erpscm.support.TestAuth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Covers the PR approval state machine end to end against real Postgres:
 * DRAFT -> PENDING_APPROVAL -> APPROVED/REJECTED, permission-gated approval,
 * the amount-based approval-limit rule, and that a real audit_logs row is
 * written for the approval.
 */
class PrApprovalFlowTest extends AbstractIntegrationTest {

    @Autowired
    private PrService prService;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private UomRepository uomRepository;
    @Autowired
    private AuditLogRepository auditLogRepository;
    @Autowired
    private TestAuth testAuth;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    private CreatePrRequest onePrLine(BigDecimal qty, BigDecimal unitPrice) {
        Item item = itemRepository.findByItemCode("ITEM-A4PAPER").orElseThrow();
        Uom uom = uomRepository.findById(item.getUom().getId()).orElseThrow();
        return new CreatePrRequest("office supplies restock",
                List.of(new CreatePrLineRequest(item.getId(), qty, uom.getId(), unitPrice)));
    }

    @Test
    void fullLifecycle_draftToPendingToApproved_writesRealAuditLog() {
        testAuth.loginAs("rrequester");
        PrResponse created = prService.create("rrequester", onePrLine(BigDecimal.TEN, new BigDecimal("10.00")));
        assertThat(created.status()).isEqualTo(PrStatus.DRAFT.name());
        assertThat(created.totalAmount()).isEqualByComparingTo("100.00");

        PrResponse submitted = prService.submit(created.id(), "rrequester");
        assertThat(submitted.status()).isEqualTo(PrStatus.PENDING_APPROVAL.name());

        testAuth.loginAs("mmanager");
        PrResponse approved = prService.approve(created.id(), "mmanager");
        assertThat(approved.status()).isEqualTo(PrStatus.APPROVED.name());
        assertThat(approved.approvedById()).isNotNull();

        List<AuditLog> logs = auditLogRepository.findByEntityAndEntityId("purchase_requisitions", created.id());
        assertThat(logs).extracting(AuditLog::getAction)
                .contains(AuditAction.PR_CREATED, AuditAction.PR_SUBMITTED, AuditAction.PR_APPROVED);
        AuditLog approvalLog = logs.stream().filter(l -> l.getAction().equals(AuditAction.PR_APPROVED)).findFirst().orElseThrow();
        assertThat(approvalLog.getOldValue()).contains("PENDING_APPROVAL");
        assertThat(approvalLog.getNewValue()).contains("APPROVED");
    }

    @Test
    void approve_rejectsPastApprovalLimit_evenThoughApproverHasPrApprove() {
        testAuth.loginAs("rrequester");
        // lowlimitmanager has approval_limit = 100.00; make the PR total exceed it.
        PrResponse created = prService.create("rrequester", onePrLine(new BigDecimal("50"), new BigDecimal("10.00")));
        prService.submit(created.id(), "rrequester");
        assertThat(created.totalAmount()).isEqualByComparingTo("500.00");

        testAuth.loginAs("lowlimitmanager");
        assertThrows(ApprovalLimitExceededException.class, () -> prService.approve(created.id(), "lowlimitmanager"));
    }

    @Test
    void approve_deniedForUserWithoutPrApprovePermission_atServiceLayer() {
        testAuth.loginAs("rrequester");
        PrResponse created = prService.create("rrequester", onePrLine(BigDecimal.ONE, new BigDecimal("5.00")));
        prService.submit(created.id(), "rrequester");

        // rrequester only has PR_CREATE/PR_VIEW - no PR_APPROVE. This must be rejected
        // by @PreAuthorize at the service layer, not merely hidden in a UI.
        testAuth.loginAs("rrequester");
        assertThrows(AccessDeniedException.class, () -> prService.approve(created.id(), "rrequester"));
    }

    @Test
    void approve_cannotBeAppliedTwice_stateTransitionGuard() {
        testAuth.loginAs("rrequester");
        PrResponse created = prService.create("rrequester", onePrLine(BigDecimal.ONE, new BigDecimal("5.00")));
        prService.submit(created.id(), "rrequester");

        testAuth.loginAs("mmanager");
        prService.approve(created.id(), "mmanager");

        assertThrows(InvalidStateTransitionException.class, () -> prService.approve(created.id(), "mmanager"));
    }
}
