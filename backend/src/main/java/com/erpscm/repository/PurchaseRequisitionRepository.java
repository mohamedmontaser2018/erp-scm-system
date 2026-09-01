package com.erpscm.repository;

import com.erpscm.entity.PurchaseRequisition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface PurchaseRequisitionRepository extends JpaRepository<PurchaseRequisition, Long>,
        JpaSpecificationExecutor<PurchaseRequisition> {
    Optional<PurchaseRequisition> findByPrNumber(String prNumber);
}
