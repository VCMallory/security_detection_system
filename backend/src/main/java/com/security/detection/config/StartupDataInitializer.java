package com.security.detection.config;

import com.security.detection.service.DefaultCategoryBootstrapService;
import com.security.detection.service.ModelCatalogService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupDataInitializer implements ApplicationRunner {

    private final DefaultCategoryBootstrapService categoryBootstrapService;
    private final ModelCatalogService modelCatalogService;

    public StartupDataInitializer(DefaultCategoryBootstrapService categoryBootstrapService,
                                  ModelCatalogService modelCatalogService) {
        this.categoryBootstrapService = categoryBootstrapService;
        this.modelCatalogService = modelCatalogService;
    }

    @Override
    public void run(ApplicationArguments args) {
        categoryBootstrapService.ensureCategories();
        modelCatalogService.ensureCatalogModels();
    }
}
