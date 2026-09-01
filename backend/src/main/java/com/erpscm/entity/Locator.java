package com.erpscm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "locators")
@Getter
@Setter
@NoArgsConstructor
public class Locator extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "subinventory_id", nullable = false)
    private Subinventory subinventory;

    @Column(name = "locator_code", nullable = false, length = 50)
    private String locatorCode;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
