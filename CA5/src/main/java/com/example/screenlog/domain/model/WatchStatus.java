package com.example.screenlog.domain.model;

public enum WatchStatus {
    PLAN_TO_WATCH("Plan to watch"),
    WATCHING("Watching"),
    COMPLETED("Completed"),
    DROPPED("Dropped");

    private final String label;

    WatchStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
