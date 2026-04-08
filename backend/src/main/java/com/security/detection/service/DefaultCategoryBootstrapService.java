package com.security.detection.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.detection.entity.DangerousItemCategory;
import com.security.detection.repo.DangerousItemCategoryRepository;
import lombok.Data;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DefaultCategoryBootstrapService {

    private static final String CATEGORY_RESOURCE = "bootstrap/default-categories.json";

    private final DangerousItemCategoryRepository repo;
    private final ObjectMapper objectMapper;

    public DefaultCategoryBootstrapService(DangerousItemCategoryRepository repo, ObjectMapper objectMapper) {
        this.repo = repo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void ensureCategories() {
        Map<String, DangerousItemCategory> existing = repo.findAll().stream()
                .collect(Collectors.toMap(DangerousItemCategory::getCategoryCode, item -> item, (a, b) -> a));

        for (CategorySeed seed : loadSeeds()) {
            if (existing.containsKey(seed.getCategoryCode())) continue;

            DangerousItemCategory category = new DangerousItemCategory();
            category.setCategoryCode(seed.getCategoryCode());
            category.setCategoryName(seed.getCategoryName());
            category.setRiskLevel(seed.getRiskLevel());
            category.setDescription(seed.getDescription());
            category.setStatus(seed.getStatus());
            category.setSortNo(seed.getSortNo());
            repo.save(category);
        }
    }

    private List<CategorySeed> loadSeeds() {
        try (InputStream inputStream = new ClassPathResource(CATEGORY_RESOURCE).getInputStream()) {
            return objectMapper.readValue(inputStream, new TypeReference<List<CategorySeed>>() {});
        } catch (Exception e) {
            throw new IllegalStateException("加载内置危险品类目失败", e);
        }
    }

    @Data
    public static class CategorySeed {
        private String categoryCode;
        private String categoryName;
        private Integer riskLevel;
        private String description;
        private Integer status;
        private Integer sortNo;
    }
}
