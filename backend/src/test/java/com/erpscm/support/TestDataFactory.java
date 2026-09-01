package com.erpscm.support;

import com.erpscm.dto.pr.CreatePrLineRequest;
import com.erpscm.dto.pr.CreatePrRequest;
import com.erpscm.dto.pr.PrResponse;
import com.erpscm.dto.po.CreatePoRequest;
import com.erpscm.dto.po.PoResponse;
import com.erpscm.entity.Item;
import com.erpscm.entity.Uom;
import com.erpscm.repository.ItemRepository;
import com.erpscm.repository.SupplierRepository;
import com.erpscm.repository.UomRepository;
import com.erpscm.repository.WarehouseRepository;
import com.erpscm.service.PoService;
import com.erpscm.service.PrService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Builds a real, approved PO end to end (PR create -> submit -> approve ->
 * PR-to-PO conversion) against the seeded reference data from
 * V2__seed_rbac_and_masters.sql, so each test gets a fresh PO with a known
 * ordered quantity to receive against.
 */
@Component
public class TestDataFactory {

    @Autowired
    private PrService prService;
    @Autowired
    private PoService poService;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private UomRepository uomRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private TestAuth testAuth;

    /** Creates and fully approves a PO for ITEM-LAPTOP with the given ordered quantity, unit price low enough to stay under the default manager's approval limit unless overridden. */
    public PoResponse buildApprovedPo(BigDecimal quantity, BigDecimal unitPrice, String approverUsername) {
        Item item = itemRepository.findByItemCode("ITEM-LAPTOP").orElseThrow();
        Uom uom = uomRepository.findById(item.getUom().getId()).orElseThrow();

        testAuth.loginAs("rrequester");
        PrResponse pr = prService.create("rrequester", new CreatePrRequest(
                "test requisition",
                List.of(new CreatePrLineRequest(item.getId(), quantity, uom.getId(), unitPrice))));
        prService.submit(pr.id(), "rrequester");

        testAuth.loginAs(approverUsername);
        prService.approve(pr.id(), approverUsername);

        Long supplierId = supplierRepository.findAll().get(0).getId();
        Long warehouseId = warehouseRepository.findAll().get(0).getId();

        testAuth.loginAs(approverUsername);
        PoResponse po = poService.createFromApprovedPr(new CreatePoRequest(pr.id(), supplierId, null, warehouseId));
        testAuth.clear();
        return po;
    }
}
