package com.erpscm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Current on-hand balance per item/warehouse/subinventory/locator.
 * Mutated exclusively via the atomic upsert in
 * OnhandQuantityRepository#upsertIncrement (INSERT ... ON CONFLICT DO UPDATE)
 * so concurrent receipts against the same location never lose an update.
 */
@Entity
@Table(name = "onhand_quantities")
@Getter
@Setter
@NoArgsConstructor
public class OnhandQuantity extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @ManyToOne
    @JoinColumn(name = "subinventory_id", nullable = false)
    private Subinventory subinventory;

    @ManyToOne
    @JoinColumn(name = "locator_id", nullable = false)
    private Locator locator;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
