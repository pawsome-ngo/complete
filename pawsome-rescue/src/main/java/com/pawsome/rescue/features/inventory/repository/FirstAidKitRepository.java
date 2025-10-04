package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.FirstAidKit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FirstAidKitRepository extends JpaRepository<FirstAidKit, Long> {
    Optional<FirstAidKit> findByUserId(Long userId);
}