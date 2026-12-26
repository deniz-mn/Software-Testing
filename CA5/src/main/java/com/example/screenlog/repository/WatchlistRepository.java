package com.example.screenlog.repository;

import com.example.screenlog.domain.model.WatchStatus;
import com.example.screenlog.domain.model.WatchlistEntry;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository {
    boolean add(WatchlistEntry entry);
    List<WatchlistEntry> findByUserEmail(String userEmail);
    Optional<WatchlistEntry> findByUserEmailAndTitleId(String userEmail, String titleId);
    boolean updateStatus(String userEmail, String titleId, WatchStatus status);
}
