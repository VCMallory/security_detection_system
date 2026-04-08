package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.dto.ModelDtos;
import com.security.detection.entity.ModelVersion;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.ModelCatalogService;
import com.security.detection.service.ModelService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/models")
public class ModelController {

    private final ModelService service;
    private final ModelCatalogService catalogService;
    private final AuditService auditService;

    public ModelController(ModelService service, ModelCatalogService catalogService, AuditService auditService) {
        this.service = service;
        this.catalogService = catalogService;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<ModelVersion>> list() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/catalog")
    public ApiResponse<List<ModelDtos.CatalogItem>> catalog() {
        return ApiResponse.ok(catalogService.listCatalog());
    }

    @PostMapping("/catalog/{catalogId}/import")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ModelVersion> importCatalog(@PathVariable String catalogId, HttpServletRequest request) {
        ModelVersion m = catalogService.importCatalog(catalogId);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "IMPORT_MODEL", "MODEL", m.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS",
                "导入公开模型 " + m.getModelName() + ":" + m.getVersionNo());
        return ApiResponse.ok(m);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ModelVersion> create(@Valid @RequestBody ModelDtos.CreateOrUpdate req, HttpServletRequest request) {
        ModelVersion m = service.create(req);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "CREATE_MODEL", "MODEL", m.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "创建模型 " + m.getModelName() + ":" + m.getVersionNo());
        return ApiResponse.ok(m);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ModelVersion> update(@PathVariable Long id, @Valid @RequestBody ModelDtos.CreateOrUpdate req, HttpServletRequest request) {
        ModelVersion m = service.update(id, req);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "UPDATE_MODEL", "MODEL", m.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "更新模型 " + m.getModelName() + ":" + m.getVersionNo());
        return ApiResponse.ok(m);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> activate(@PathVariable Long id, HttpServletRequest request) {
        service.activate(id);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "ACTIVATE_MODEL", "MODEL", id,
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "启用模型 id=" + id);
        return ApiResponse.ok("activated", null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        service.delete(id);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "DELETE_MODEL", "MODEL", id,
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "删除模型 id=" + id);
        return ApiResponse.ok("deleted", null);
    }
}
