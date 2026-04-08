package com.security.detection.service;

import com.security.detection.dto.CategoryDtos;
import com.security.detection.entity.DangerousItemCategory;
import com.security.detection.repo.DangerousItemCategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final DangerousItemCategoryRepository repo;

    public CategoryService(DangerousItemCategoryRepository repo) {
        this.repo = repo;
    }

    public List<DangerousItemCategory> list() {
        return repo.findAll();
    }

    public DangerousItemCategory create(CategoryDtos.CreateOrUpdate req) {
        DangerousItemCategory c = new DangerousItemCategory();
        apply(c, req);
        return repo.save(c);
    }

    public DangerousItemCategory update(Long id, CategoryDtos.CreateOrUpdate req) {
        DangerousItemCategory c = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("类别不存在"));
        apply(c, req);
        return repo.save(c);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    private void apply(DangerousItemCategory c, CategoryDtos.CreateOrUpdate req) {
        c.setCategoryCode(req.getCategoryCode());
        c.setCategoryName(req.getCategoryName());
        c.setRiskLevel(req.getRiskLevel());
        c.setDescription(req.getDescription());
        c.setStatus(req.getStatus());
        c.setSortNo(req.getSortNo());
    }
}
