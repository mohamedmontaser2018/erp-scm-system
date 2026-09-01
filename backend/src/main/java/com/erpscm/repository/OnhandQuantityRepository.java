package com.erpscm.repository;

import com.erpscm.entity.OnhandQuantity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface OnhandQuantityRepository extends JpaRepository<OnhandQuantity, Long> {

    Optional<OnhandQuantity> findByItemIdAndSubinventoryIdAndLocatorId(Long itemId, Long subinventoryId, Long locatorId);

    /**
     * Atomic upsert: INSERT ... ON CONFLICT (item_id, subinventory_id,
     * locator_id) DO UPDATE SET quantity = quantity + EXCLUDED.quantity.
     * Postgres resolves the conflict and applies the increment as a single
     * indivisible statement, so two concurrent receipts against the same
     * item/location are both durably reflected — neither can read-modify-write
     * over the other's update, because there is no separate application-side
     * read step to race on.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO onhand_quantities
                (item_id, warehouse_id, subinventory_id, locator_id, quantity, status, created_at, updated_at, version)
            VALUES
                (:itemId, :warehouseId, :subinventoryId, :locatorId, :qty, 'ACTIVE', now(), now(), 0)
            ON CONFLICT (item_id, subinventory_id, locator_id)
            DO UPDATE SET quantity = onhand_quantities.quantity + EXCLUDED.quantity,
                          updated_at = now(),
                          version = onhand_quantities.version + 1
            """, nativeQuery = true)
    void upsertIncrement(@Param("itemId") Long itemId,
                          @Param("warehouseId") Long warehouseId,
                          @Param("subinventoryId") Long subinventoryId,
                          @Param("locatorId") Long locatorId,
                          @Param("qty") BigDecimal qty);
}
