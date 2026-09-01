package com.erpscm.controller;

import com.erpscm.dto.po.CreatePoRequest;
import com.erpscm.dto.po.PoResponse;
import com.erpscm.service.PoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PoController {

    private final PoService poService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PoResponse create(@Valid @RequestBody CreatePoRequest request) {
        return poService.createFromApprovedPr(request);
    }

    @GetMapping("/{id}")
    public PoResponse get(@PathVariable Long id) {
        return poService.get(id);
    }

    @GetMapping
    public List<PoResponse> list() {
        return poService.list();
    }
}
