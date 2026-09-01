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

@Entity
@Table(name = "receipt_lines")
@Getter
@Setter
@NoArgsConstructor
public class ReceiptLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "receipt_id", nullable = false)
    private Receipt receipt;

    @ManyToOne
    @JoinColumn(name = "purchase_order_line_id", nullable = false)
    private PurchaseOrderLine purchaseOrderLine;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "quantity_received", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityReceived;

    @ManyToOne
    @JoinColumn(name = "subinventory_id", nullable = false)
    private Subinventory subinventory;

    @ManyToOne
    @JoinColumn(name = "locator_id", nullable = false)
    private Locator locator;

    @Column(name = "inspection_status", nullable = false, length = 30)
    private String inspectionStatus = "ACCEPTED";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
