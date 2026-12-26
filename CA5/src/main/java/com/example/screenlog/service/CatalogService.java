package com.example.screenlog.service;

import com.example.screenlog.domain.model.MediaTitle;
import com.example.screenlog.repository.MediaTitleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class CatalogService {
    private final MediaTitleRepository titleRepository;

    public CatalogService(MediaTitleRepository titleRepository) {
        this.titleRepository = titleRepository;
    }

    public List<MediaTitle> search(String query, String genre) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String normalizedGenre = genre == null ? "" : genre.trim();

        return titleRepository.findAll().stream()
                .filter(title -> normalizedQuery.isBlank()
                        || title.title().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || title.synopsis().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || title.creator().toLowerCase(Locale.ROOT).contains(normalizedQuery))
                .filter(title -> normalizedGenre.isBlank()
                        || title.genre().equalsIgnoreCase(normalizedGenre))
                .toList();
    }

    public int getCatalogSize() {
        return titleRepository.findAll().size();
    }

    public MediaTitle getTitle(String id) {
        return titleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Title not found."));
    }

    public List<String> getGenres() {
        return titleRepository.findAll().stream()
                .map(MediaTitle::genre)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
