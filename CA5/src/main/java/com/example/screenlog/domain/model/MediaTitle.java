package com.example.screenlog.domain.model;

public record MediaTitle(
        String id,
        String title,
        String contentType,
        String genre,
        int releaseYear,
        int runtimeMinutes,
        double rating,
        String creator,
        String synopsis
) { }
