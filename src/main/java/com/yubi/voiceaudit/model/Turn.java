package com.yubi.voiceaudit.model;

public record Turn(
        int turnIndex,
        String speaker,   // "AGENT" or "USER"
        String text,
        long timestampMs
) {
    public boolean isAgent() {
        return "AGENT".equalsIgnoreCase(speaker);
    }
}