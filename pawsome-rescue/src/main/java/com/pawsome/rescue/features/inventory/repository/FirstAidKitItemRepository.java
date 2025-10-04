package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.FirstAidKitItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FirstAidKitItemRepository extends JpaRepository<FirstAidKitItem, Long> {
    // Add this method
    List<FirstAidKitItem> findByInventoryItemId(Long inventoryItemId);
}