package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    @Query("SELECT count(i) FROM InventoryItem i WHERE i.quantity <= i.lowStockThreshold")
    long countLowStockItems();
}