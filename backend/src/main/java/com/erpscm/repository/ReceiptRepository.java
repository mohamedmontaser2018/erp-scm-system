package com.erpscm.repository;

import com.erpscm.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    List<Receipt> findByPurchaseOrderId(Long purchaseOrderId);
}
