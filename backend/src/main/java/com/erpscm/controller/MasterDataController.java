package com.erpscm.controller;

import com.erpscm.dto.common.ItemDto;
import com.erpscm.dto.common.LocatorDto;
import com.erpscm.dto.common.SubinventoryDto;
import com.erpscm.dto.common.SupplierDto;
import com.erpscm.dto.common.WarehouseDto;
import com.erpscm.service.MasterDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only reference-data lookups (items, warehouses, subinventories, locators, suppliers) used to populate dropdowns. */
@RestController
@RequestMapping("/api/master-data")
@RequiredArgsConstructor
public class MasterDataController {

    private final MasterDataService masterDataService;

    @GetMapping("/items")
    public List<ItemDto> items() {
        return masterDataService.listItems();
    }

    @GetMapping("/warehouses")
    public List<WarehouseDto> warehouses() {
        return masterDataService.listWarehouses();
    }

    @GetMapping("/subinventories")
    public List<SubinventoryDto> subinventories() {
        return masterDataService.listSubinventories();
    }

    @GetMapping("/locators")
    public List<LocatorDto> locators() {
        return masterDataService.listLocators();
    }

    @GetMapping("/suppliers")
    public List<SupplierDto> suppliers() {
        return masterDataService.listSuppliers();
    }
}
