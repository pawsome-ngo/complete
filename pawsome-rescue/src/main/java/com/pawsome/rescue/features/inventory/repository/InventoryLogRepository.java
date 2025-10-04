package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.InventoryLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryLogRepository extends JpaRepository<InventoryLog, Long> {
    List<InventoryLog> findTop10ByOrderByTimestampDesc();

    // Add this method
    void deleteAllByInventoryItemId(Long inventoryItemId);
}