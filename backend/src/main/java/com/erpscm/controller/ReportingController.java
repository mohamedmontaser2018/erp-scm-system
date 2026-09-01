package com.erpscm.controller;

import com.erpscm.reporting.OnhandSummaryDto;
import com.erpscm.reporting.ReportingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @GetMapping("/onhand")
    @PreAuthorize("hasAuthority('INVENTORY_VIEW')")
    public List<OnhandSummaryDto> onhandSummary() {
        return reportingService.onhandSummary();
    }
}
