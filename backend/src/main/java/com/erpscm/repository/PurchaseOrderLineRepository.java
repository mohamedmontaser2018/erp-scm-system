package com.erpscm.repository;

import com.erpscm.entity.PurchaseOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PurchaseOrderLineRepository extends JpaRepository<PurchaseOrderLine, Long> {

    List<PurchaseOrderLine> findByPurchaseOrderId(Long purchaseOrderId);

    /**
     * The over-receipt guard. This is a single atomic UPDATE: the WHERE clause
     * re-checks "would this push received past ordered" against the row's
     * CURRENT committed value at the moment Postgres takes the row lock, not
     * against a value read earlier by the application. Two concurrent receipts
     * against the same line serialize on that row lock — the second one only
     * proceeds after the first commits, and by then received_quantity already
     * reflects the first receipt, so its own WHERE check sees the true
     * remaining balance. Whichever one would overshoot updates zero rows
     * instead of corrupting the balance. This is the same guarded-update
     * family as an inventory-safe checkout decrement, just applied to a
     * "receive against remaining PO balance" invariant instead of "decrement
     * stock to zero".
     *
     * @return 1 if the increment was applied, 0 if it would have exceeded
     *         ordered_quantity (caller must treat 0 as an over-receipt reject).
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE purchase_order_lines
               SET received_quantity = received_quantity + :qty,
                   version = version + 1,
                   updated_at = now()
             WHERE id = :lineId
               AND received_quantity + :qty <= ordered_quantity
            """, nativeQuery = true)
    int tryIncrementReceivedQuantity(@Param("lineId") Long lineId, @Param("qty") BigDecimal qty);

    /**
     * Authoritative, cache-bypassing read of whether every line on a PO is
     * fully received. Deliberately a fresh SQL query rather than reading the
     * Hibernate-cached PurchaseOrderLine.receivedQuantity field, because that
     * field would still show its pre-update value in this same persistence
     * context after tryIncrementReceivedQuantity's native UPDATE runs.
     */
    @Query(value = """
            SELECT NOT EXISTS (
                SELECT 1 FROM purchase_order_lines
                 WHERE purchase_order_id = :poId AND received_quantity < ordered_quantity
            )
            """, nativeQuery = true)
    boolean isFullyReceived(@Param("poId") Long poId);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM purchase_order_lines
                 WHERE purchase_order_id = :poId AND received_quantity > 0
            )
            """, nativeQuery = true)
    boolean hasAnyReceived(@Param("poId") Long poId);
}
