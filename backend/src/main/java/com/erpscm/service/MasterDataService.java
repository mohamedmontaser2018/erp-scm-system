package com.erpscm.service;

import com.erpscm.dto.common.ItemDto;
import com.erpscm.dto.common.LocatorDto;
import com.erpscm.dto.common.SubinventoryDto;
import com.erpscm.dto.common.SupplierDto;
import com.erpscm.dto.common.WarehouseDto;
import com.erpscm.repository.ItemRepository;
import com.erpscm.repository.LocatorRepository;
import com.erpscm.repository.SubinventoryRepository;
import com.erpscm.repository.SupplierRepository;
import com.erpscm.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Read access over the reference/master data tables the procurement flow depends on. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MasterDataService {

    private final ItemRepository itemRepository;
    private final WarehouseRepository warehouseRepository;
    private final SubinventoryRepository subinventoryRepository;
    private final LocatorRepository locatorRepository;
    private final SupplierRepository supplierRepository;

    public List<ItemDto> listItems() {
        return itemRepository.findAll().stream()
                .map(i -> new ItemDto(i.getId(), i.getItemCode(), i.getDescription(),
                        i.getCategory().getId(), i.getUom().getId(), i.getUom().getCode()))
                .toList();
    }

    public List<WarehouseDto> listWarehouses() {
        return warehouseRepository.findAll().stream()
                .map(w -> new WarehouseDto(w.getId(), w.getWarehouseCode(), w.getName()))
                .toList();
    }

    public List<SubinventoryDto> listSubinventories() {
        return subinventoryRepository.findAll().stream()
                .map(s -> new SubinventoryDto(s.getId(), s.getWarehouse().getId(), s.getSubCode(), s.getName()))
                .toList();
    }

    public List<LocatorDto> listLocators() {
        return locatorRepository.findAll().stream()
                .map(l -> new LocatorDto(l.getId(), l.getSubinventory().getId(), l.getLocatorCode()))
                .toList();
    }

    public List<SupplierDto> listSuppliers() {
        return supplierRepository.findAll().stream()
                .map(s -> new SupplierDto(s.getId(), s.getSupplierCode(), s.getName()))
                .toList();
    }
}
