package com.erpscm.controller;

import com.erpscm.dto.pr.CreatePrRequest;
import com.erpscm.dto.pr.PrResponse;
import com.erpscm.dto.pr.RejectPrRequest;
import com.erpscm.entity.PrStatus;
import com.erpscm.service.PrService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-requisitions")
@RequiredArgsConstructor
public class PrController {

    private final PrService prService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PrResponse create(@Valid @RequestBody CreatePrRequest request, Authentication auth) {
        return prService.create(auth.getName(), request);
    }

    @PostMapping("/{id}/submit")
    public PrResponse submit(@PathVariable Long id, Authentication auth) {
        return prService.submit(id, auth.getName());
    }

    @PostMapping("/{id}/approve")
    public PrResponse approve(@PathVariable Long id, Authentication auth) {
        return prService.approve(id, auth.getName());
    }

    @PostMapping("/{id}/reject")
    public PrResponse reject(@PathVariable Long id, @Valid @RequestBody RejectPrRequest request, Authentication auth) {
        return prService.reject(id, auth.getName(), request.reason());
    }

    @GetMapping("/{id}")
    public PrResponse get(@PathVariable Long id) {
        return prService.get(id);
    }

    @GetMapping
    public List<PrResponse> list(@RequestParam(required = false) PrStatus status) {
        return prService.list(status);
    }
}
