package com.example.screenlog.web.controller;

import com.example.screenlog.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes a small catalog metrics endpoint. */
@RestController
public class CatalogMetricsController {
    private final CatalogService catalogService;

    public CatalogMetricsController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/internal/catalog-size")
    public int catalogSize() {
        return catalogService.search("", "").size();
    }
}
