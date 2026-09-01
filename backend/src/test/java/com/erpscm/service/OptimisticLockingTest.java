package com.erpscm.service;

import com.erpscm.AbstractIntegrationTest;
import com.erpscm.dto.pr.CreatePrLineRequest;
import com.erpscm.dto.pr.CreatePrRequest;
import com.erpscm.dto.pr.PrResponse;
import com.erpscm.entity.Item;
import com.erpscm.entity.PurchaseRequisition;
import com.erpscm.entity.Uom;
import com.erpscm.repository.ItemRepository;
import com.erpscm.repository.PurchaseRequisitionRepository;
import com.erpscm.repository.UomRepository;
import com.erpscm.support.NewTransactionHelper;
import com.erpscm.support.TestAuth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Two managers load the SAME purchase requisition and both try to edit it.
 * The @Version column on PurchaseRequisition must make the second writer's
 * commit fail cleanly (ObjectOptimisticLockingFailureException) instead of
 * silently clobbering the first manager's change.
 */
class OptimisticLockingTest extends AbstractIntegrationTest {

    @Autowired
    private PrService prService;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private UomRepository uomRepository;
    @Autowired
    private PurchaseRequisitionRepository prRepository;
    @Autowired
    private NewTransactionHelper txHelper;
    @Autowired
    private TestAuth testAuth;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    @Test
    void secondConcurrentUpdate_getsCleanOptimisticLockConflict_notASilentOverwrite() {
        testAuth.loginAs("rrequester");
        Item item = itemRepository.findByItemCode("ITEM-A4PAPER").orElseThrow();
        Uom uom = uomRepository.findById(item.getUom().getId()).orElseThrow();
        PrResponse created = prService.create("rrequester", new CreatePrRequest("initial",
                List.of(new CreatePrLineRequest(item.getId(), BigDecimal.ONE, uom.getId(), new BigDecimal("5.00")))));
        Long prId = created.id();

        // Manager A loads the PR into their own session (own transaction), then detaches -
        // simulating "manager A has this PR open in their browser".
        PurchaseRequisition managerACopy = txHelper.call(() -> {
            PurchaseRequisition pr = prRepository.findById(prId).orElseThrow();
            // force initialization before detaching so later access doesn't need the session
            pr.getJustification();
            return pr;
        });
        Long versionSeenByManagerA = managerACopy.getVersion();
        assertThat(versionSeenByManagerA).isNotNull();

        // Manager B, in a separate transaction, loads the PR fresh, edits it, and commits first.
        // This bumps the row's version past what manager A's stale in-memory copy holds.
        txHelper.run(() -> {
            PurchaseRequisition pr = prRepository.findById(prId).orElseThrow();
            pr.setJustification("edited by manager B");
            prRepository.saveAndFlush(pr);
        });
        Long versionAfterManagerB = txHelper.call(() -> prRepository.findById(prId).orElseThrow().getVersion());
        assertThat(versionAfterManagerB).as("manager B's commit must have incremented the version")
                .isGreaterThan(versionSeenByManagerA);

        // Manager A (still holding their stale, version=0 in-memory copy) now tries to save
        // their own edit. This must fail loudly, not silently overwrite manager B's change.
        managerACopy.setJustification("edited by manager A - based on stale data");
        assertThrows(OptimisticLockingFailureException.class,
                () -> txHelper.run(() -> prRepository.saveAndFlush(managerACopy)));

        // The row must still hold manager B's change, proving no silent overwrite happened.
        PurchaseRequisition finalState = prRepository.findById(prId).orElseThrow();
        assertThat(finalState.getJustification()).isEqualTo("edited by manager B");
        assertThat(finalState.getVersion()).isEqualTo(versionAfterManagerB);
    }
}
