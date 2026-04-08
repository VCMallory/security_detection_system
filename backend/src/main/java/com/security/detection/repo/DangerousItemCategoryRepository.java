package com.security.detection.repo;

import com.security.detection.entity.DangerousItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DangerousItemCategoryRepository extends JpaRepository<DangerousItemCategory, Long> {
}
