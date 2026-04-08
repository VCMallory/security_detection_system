package com.security.detection.service;

import com.security.detection.dto.ModelDtos;
import com.security.detection.entity.ModelVersion;
import com.security.detection.repo.ModelVersionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ModelService {

    private final ModelVersionRepository repo;

    public ModelService(ModelVersionRepository repo) {
        this.repo = repo;
    }

    public List<ModelVersion> list() {
        return repo.findAll(Sort.by(
                Sort.Order.desc("isActive"),
                Sort.Order.desc("updatedAt"),
                Sort.Order.asc("modelName")
        ));
    }

    public ModelVersion create(ModelDtos.CreateOrUpdate req) {
        ModelVersion m = new ModelVersion();
        apply(m, req);
        if (m.getIsActive() != null && m.getIsActive() == 1) {
            deactivateOthers(null);
        }
        return repo.save(m);
    }

    public ModelVersion update(Long id, ModelDtos.CreateOrUpdate req) {
        ModelVersion m = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("模型不存在"));
        apply(m, req);
        if (m.getIsActive() != null && m.getIsActive() == 1) {
            deactivateOthers(id);
        }
        return repo.save(m);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    @Transactional
    public void activate(Long id) {
        deactivateOthers(id);
        ModelVersion target = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("模型不存在"));
        target.setIsActive(1);
        repo.save(target);
    }

    public ModelVersion getActive() {
        return repo.findByIsActive(1).orElse(null);
    }

    private void apply(ModelVersion m, ModelDtos.CreateOrUpdate req) {
        m.setModelName(req.getModelName());
        m.setVersionNo(req.getVersionNo());
        m.setFrameworkType(req.getFrameworkType());
        m.setModelPath(req.getModelPath());
        m.setInputSize(req.getInputSize());
        m.setThresholdDefault(req.getThresholdDefault());
        m.setIsActive(req.getIsActive());
        m.setRemark(req.getRemark());
    }

    private void deactivateOthers(Long excludeId) {
        repo.findAll().forEach(m -> {
            boolean shouldSkip = excludeId != null && excludeId.equals(m.getId());
            if (!shouldSkip && m.getIsActive() != null && m.getIsActive() == 1) {
                m.setIsActive(0);
                repo.save(m);
            }
        });
    }
}
