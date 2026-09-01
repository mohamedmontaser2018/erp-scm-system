package com.erpscm.reporting;

import com.erpscm.repository.OnhandQuantityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportingService {

    private final OnhandQuantityRepository onhandQuantityRepository;

    @Transactional(readOnly = true)
    public List<OnhandSummaryDto> onhandSummary() {
        return onhandQuantityRepository.findAll().stream()
                .map(oh -> new OnhandSummaryDto(
                        oh.getItem().getId(),
                        oh.getItem().getItemCode(),
                        oh.getWarehouse().getWarehouseCode(),
                        oh.getSubinventory().getSubCode(),
                        oh.getLocator().getLocatorCode(),
                        oh.getQuantity()))
                .toList();
    }
}
