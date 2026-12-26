package com.example.screenlog.service;

import com.example.screenlog.domain.model.MediaTitle;
import com.example.screenlog.domain.model.WatchStatus;
import com.example.screenlog.domain.model.WatchlistEntry;
import com.example.screenlog.domain.model.WatchlistItem;
import com.example.screenlog.repository.MediaTitleRepository;
import com.example.screenlog.repository.WatchlistRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class WatchlistService {
    private final WatchlistRepository watchlistRepository;
    private final MediaTitleRepository titleRepository;

    public WatchlistService(WatchlistRepository watchlistRepository, MediaTitleRepository titleRepository) {
        this.watchlistRepository = watchlistRepository;
        this.titleRepository = titleRepository;
    }

    public boolean add(String userEmail, String titleId) {
        if (userEmail == null || userEmail.isBlank()) {
            throw new IllegalArgumentException("Please log in first.");
        }
        titleRepository.findById(titleId)
                .orElseThrow(() -> new IllegalArgumentException("Title not found."));
        WatchlistEntry entry = new WatchlistEntry(userEmail, titleId, WatchStatus.PLAN_TO_WATCH, LocalDate.now());
        return watchlistRepository.add(entry);
    }

    public void updateStatus(String userEmail, String titleId, WatchStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Please select a valid status.");
        }
        boolean updated = watchlistRepository.updateStatus(userEmail, titleId, status);
        if (!updated) {
            throw new IllegalArgumentException("This title is not in your watchlist.");
        }
    }

    public List<WatchlistItem> findItems(String userEmail) {
        return watchlistRepository.findByUserEmail(userEmail).stream()
                .flatMap(entry -> titleRepository.findById(entry.titleId())
                        .map(title -> new WatchlistItem(title, entry))
                        .stream())
                .toList();
    }

    public Set<String> findTitleIds(String userEmail) {
        return watchlistRepository.findByUserEmail(userEmail).stream()
                .map(WatchlistEntry::titleId)
                .collect(Collectors.toUnmodifiableSet());
    }
}
