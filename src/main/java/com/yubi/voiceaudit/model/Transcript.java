package com.yubi.voiceaudit.model;

import java.util.List;

public record Transcript(
        String callId,
        List<Turn> turns
) {
}