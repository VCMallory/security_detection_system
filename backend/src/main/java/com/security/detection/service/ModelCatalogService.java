package com.security.detection.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.detection.dto.ModelDtos;
import com.security.detection.entity.ModelVersion;
import com.security.detection.repo.ModelVersionRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ModelCatalogService {

    private static final String CATALOG_RESOURCE = "bootstrap/model-catalog.json";

    private final ModelVersionRepository repo;
    private final ObjectMapper objectMapper;

    public ModelCatalogService(ModelVersionRepository repo, ObjectMapper objectMapper) {
        this.repo = repo;
        this.objectMapper = objectMapper;
    }

    public List<ModelDtos.CatalogItem> listCatalog() {
        List<ModelDtos.CatalogItem> items = loadCatalog();
        Map<String, ModelVersion> existing = repo.findAll().stream()
                .collect(Collectors.toMap(this::catalogKey, item -> item, (a, b) -> a, LinkedHashMap::new));

        for (ModelDtos.CatalogItem item : items) {
            ModelVersion imported = existing.get(catalogKey(item.getModelName(), item.getVersionNo()));
            if (imported != null) {
                item.setImportedModelId(imported.getId());
                item.setImportedModelActive(imported.getIsActive());
            }
        }
        return items;
    }

    @Transactional
    public ModelVersion importCatalog(String catalogId) {
        ModelDtos.CatalogItem item = findCatalogItem(catalogId);
        ModelVersion model = repo.findByModelNameAndVersionNo(item.getModelName(), item.getVersionNo())
                .orElseGet(ModelVersion::new);

        Integer currentActive = model.getIsActive();
        applyCatalogItem(model, item);
        if (currentActive != null) {
            model.setIsActive(currentActive);
        } else if (Boolean.TRUE.equals(item.getDefaultActive()) && !repo.findByIsActive(1).isPresent()) {
            model.setIsActive(1);
        } else {
            model.setIsActive(0);
        }
        return repo.save(model);
    }

    @Transactional
    public void ensureCatalogModels() {
        boolean hasActiveModel = repo.findByIsActive(1).isPresent();
        for (ModelDtos.CatalogItem item : loadCatalog()) {
            Optional<ModelVersion> existing = repo.findByModelNameAndVersionNo(item.getModelName(), item.getVersionNo());
            if (existing.isPresent()) continue;

            ModelVersion model = new ModelVersion();
            applyCatalogItem(model, item);
            if (Boolean.TRUE.equals(item.getDefaultActive()) && !hasActiveModel) {
                model.setIsActive(1);
                hasActiveModel = true;
            } else if (model.getIsActive() == null) {
                model.setIsActive(0);
            }
            repo.save(model);
        }
    }

    private void applyCatalogItem(ModelVersion model, ModelDtos.CatalogItem item) {
        model.setModelName(item.getModelName());
        model.setVersionNo(item.getVersionNo());
        model.setFrameworkType(item.getFrameworkType());
        model.setModelPath(item.getModelPath());
        model.setInputSize(item.getInputSize());
        model.setThresholdDefault(item.getThresholdDefault());
        model.setIsActive(Boolean.TRUE.equals(item.getDefaultActive()) ? 1 : 0);
        model.setRemark(item.getRemark());
    }

    private ModelDtos.CatalogItem findCatalogItem(String catalogId) {
        return loadCatalog().stream()
                .filter(item -> catalogId.equals(item.getCatalogId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("公开模型不存在: " + catalogId));
    }

    private List<ModelDtos.CatalogItem> loadCatalog() {
        try (InputStream inputStream = new ClassPathResource(CATALOG_RESOURCE).getInputStream()) {
            return objectMapper.readValue(inputStream, new TypeReference<List<ModelDtos.CatalogItem>>() {});
        } catch (Exception e) {
            throw new IllegalStateException("加载内置模型目录失败", e);
        }
    }

    private String catalogKey(ModelVersion model) {
        return catalogKey(model.getModelName(), model.getVersionNo());
    }

    private String catalogKey(String modelName, String versionNo) {
        return (modelName == null ? "" : modelName.trim()) + "::" + (versionNo == null ? "" : versionNo.trim());
    }
}
