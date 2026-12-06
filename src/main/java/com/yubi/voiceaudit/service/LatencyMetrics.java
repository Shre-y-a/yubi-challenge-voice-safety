package com.yubi.voiceaudit.service;

import java.util.Map;

public record LatencyMetrics(
        int totalAudited,
        int compliantCount,
        int violationCount,
        long totalDurationMs,
        double throughputCallsPerSec,
        double p50Micros,
        double p95Micros,
        double p99Micros,
        Map<String, Long> violationBreakdown
) {
}