package com.example.screenlog.web.controller;

import com.example.screenlog.domain.model.MediaTitle;
import com.example.screenlog.service.CatalogService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/titles")
public class TitleApiController {
    private final CatalogService catalogService;

    public TitleApiController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/{titleId}")
    public MediaTitle titleDetails(@PathVariable String titleId) {
        try {
            return catalogService.getTitle(titleId);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
