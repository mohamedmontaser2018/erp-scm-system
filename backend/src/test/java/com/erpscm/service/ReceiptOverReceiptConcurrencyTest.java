package com.erpscm.service;

import com.erpscm.AbstractIntegrationTest;
import com.erpscm.dto.po.PoResponse;
import com.erpscm.dto.receipt.CreateReceiptRequest;
import com.erpscm.dto.receipt.ReceiptLineRequest;
import com.erpscm.entity.OnhandQuantity;
import com.erpscm.entity.PurchaseOrderLine;
import com.erpscm.exception.OverReceiptException;
import com.erpscm.repository.LocatorRepository;
import com.erpscm.repository.OnhandQuantityRepository;
import com.erpscm.repository.PurchaseOrderLineRepository;
import com.erpscm.repository.SubinventoryRepository;
import com.erpscm.security.AppUserDetailsService;
import com.erpscm.security.AppUserPrincipal;
import com.erpscm.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * THE CENTERPIECE TEST.
 *
 * A PO line is ordered for exactly 10 units. Two threads race to post a
 * receipt of 6 units each against that SAME line at (as close to) the same
 * instant, via two independent transactions/connections — 6 + 6 = 12 would
 * over-receive a line ordered for 10. Exactly one of the two receipts must
 * succeed; the other must be rejected with OverReceiptException, and the
 * final received_quantity/on-hand balance must reflect only the one that
 * actually won, never a lost-update overshoot and never a silently dropped
 * increment.
 */
class ReceiptOverReceiptConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private ReceiptService receiptService;
    @Autowired
    private PurchaseOrderLineRepository poLineRepository;
    @Autowired
    private OnhandQuantityRepository onhandQuantityRepository;
    @Autowired
    private SubinventoryRepository subinventoryRepository;
    @Autowired
    private LocatorRepository locatorRepository;
    @Autowired
    private AppUserDetailsService userDetailsService;

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void concurrentReceipts_cannotOverReceiveAPoLine_andOnHandReflectsOnlyTheWinner() throws Exception {
        PoResponse po = testDataFactory.buildApprovedPo(BigDecimal.TEN, new BigDecimal("50.00"), "mmanager");
        Long poLineId = po.lines().get(0).id();
        Long itemId = po.lines().get(0).itemId();
        Long subId = subinventoryRepository.findAll().get(0).getId();
        Long locId = locatorRepository.findAll().get(0).getId();
        BigDecimal onhandBefore = onhandQuantityRepository
                .findByItemIdAndSubinventoryIdAndLocatorId(itemId, subId, locId)
                .map(OnhandQuantity::getQuantity)
                .orElse(BigDecimal.ZERO);

        int threadCount = 2;
        BigDecimal qtyEach = new BigDecimal("6"); // 6 + 6 = 12 > ordered 10
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch goLatch = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger overReceiptRejections = new AtomicInteger();

        List<Future<?>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            futures.add(pool.submit(() -> {
                AppUserPrincipal principal = (AppUserPrincipal) userDetailsService.loadUserByUsername("wclerk");
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
                try {
                    readyLatch.countDown();
                    goLatch.await(10, TimeUnit.SECONDS);
                    receiptService.postReceipt(new CreateReceiptRequest(po.id(),
                            List.of(new ReceiptLineRequest(poLineId, qtyEach, subId, locId))), "wclerk");
                    succeeded.incrementAndGet();
                } catch (OverReceiptException e) {
                    overReceiptRejections.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        readyLatch.await(20, TimeUnit.SECONDS);
        goLatch.countDown();
        for (Future<?> f : futures) {
            f.get(120, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(succeeded.get()).as("exactly one of the two racing receipts should win").isEqualTo(1);
        assertThat(overReceiptRejections.get()).as("the other must be rejected as an over-receipt").isEqualTo(1);

        PurchaseOrderLine line = poLineRepository.findById(poLineId).orElseThrow();
        assertThat(line.getReceivedQuantity()).as("received_quantity must equal exactly one winning receipt, never both")
                .isEqualByComparingTo("6");

        OnhandQuantity onhand = onhandQuantityRepository
                .findByItemIdAndSubinventoryIdAndLocatorId(line.getItem().getId(), subId, locId)
                .orElseThrow();
        BigDecimal onhandDelta = onhand.getQuantity().subtract(onhandBefore);
        assertThat(onhandDelta).as("on-hand must increase by exactly the winning receipt's quantity, not both")
                .isEqualByComparingTo("6");
    }
}
