package com.example.screenlog.domain.model;

import java.time.LocalDate;

public record WatchlistEntry(
        String userEmail,
        String titleId,
        WatchStatus status,
        LocalDate addedOn
) { }
