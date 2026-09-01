package com.erpscm.repository;

import com.erpscm.entity.PurchaseRequisitionLine;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRequisitionLineRepository extends JpaRepository<PurchaseRequisitionLine, Long> {
}
