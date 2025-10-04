package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.RequisitionItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequisitionItemRepository extends JpaRepository<RequisitionItem, Long> {
    // Add this method
    void deleteAllByInventoryItemId(Long inventoryItemId);
}