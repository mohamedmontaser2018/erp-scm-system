package com.erpscm.controller;

import com.erpscm.dto.receipt.CreateReceiptRequest;
import com.erpscm.dto.receipt.ReceiptResponse;
import com.erpscm.service.ReceiptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReceiptResponse post(@Valid @RequestBody CreateReceiptRequest request, Authentication auth) {
        return receiptService.postReceipt(request, auth.getName());
    }

    @GetMapping("/by-po/{poId}")
    public List<ReceiptResponse> byPurchaseOrder(@PathVariable Long poId) {
        return receiptService.listByPurchaseOrder(poId);
    }
}
