package com.erpscm.repository;

import com.erpscm.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findBySourceTypeAndSourceId(String sourceType, Long sourceId);
    List<InventoryTransaction> findByItemId(Long itemId);
}
