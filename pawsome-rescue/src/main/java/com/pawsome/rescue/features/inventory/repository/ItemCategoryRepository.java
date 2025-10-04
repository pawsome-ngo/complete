package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.ItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemCategoryRepository extends JpaRepository<ItemCategory, Long> {
}