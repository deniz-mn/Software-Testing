package com.example.screenlog.repository;

import com.example.screenlog.domain.model.WatchStatus;
import com.example.screenlog.domain.model.WatchlistEntry;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoryWatchlistRepository implements WatchlistRepository {
    private final ConcurrentMap<String, WatchlistEntry> entries = new ConcurrentHashMap<>();

    @Override
    public boolean add(WatchlistEntry entry) {
        return entries.putIfAbsent(key(entry.userEmail(), entry.titleId()), entry) == null;
    }

    @Override
    public List<WatchlistEntry> findByUserEmail(String userEmail) {
        return entries.values().stream()
                .filter(entry -> entry.userEmail().equalsIgnoreCase(userEmail))
                .sorted(Comparator.comparing(WatchlistEntry::addedOn).reversed())
                .toList();
    }

    @Override
    public Optional<WatchlistEntry> findByUserEmailAndTitleId(String userEmail, String titleId) {
        return Optional.ofNullable(entries.get(key(userEmail, titleId)));
    }

    @Override
    public boolean updateStatus(String userEmail, String titleId, WatchStatus status) {
        String key = key(userEmail, titleId);
        return entries.computeIfPresent(key, (ignored, current) ->
                new WatchlistEntry(current.userEmail(), current.titleId(), status, current.addedOn())) != null;
    }

    private String key(String userEmail, String titleId) {
        return userEmail.toLowerCase(Locale.ROOT) + "::" + titleId;
    }
}
