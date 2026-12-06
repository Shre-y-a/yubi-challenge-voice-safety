package com.yubi.voiceaudit.service;

import com.yubi.voiceaudit.engine.RuleEngine;
import com.yubi.voiceaudit.generator.TranscriptGenerator;
import com.yubi.voiceaudit.model.AuditResult;
import com.yubi.voiceaudit.model.Transcript;
import com.yubi.voiceaudit.repository.AuditResultRepository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class AuditBatchService {

    private final TranscriptGenerator generator;
    private final RuleEngine ruleEngine;
    private final AuditResultRepository repository;
    private final AtomicReference<LatencyMetrics> latestMetrics = new AtomicReference<>();

    public AuditBatchService(
            TranscriptGenerator generator,
            RuleEngine ruleEngine,
            AuditResultRepository repository) {
        this.generator = generator;
        this.ruleEngine = ruleEngine;
        this.repository = repository;
    }

    public LatencyMetrics runBatchAudit(int count) {
        List<Transcript> transcripts = generator.generateBatch(count);

        long batchStart = System.currentTimeMillis();
        List<AuditResult> results = transcripts.parallelStream()
                .map(ruleEngine::evaluate)
                .toList();
        long batchDurationMs = Math.max(1, System.currentTimeMillis() - batchStart);

        long[] latencies = new long[results.size()];
        Map<String, Long> breakdown = new ConcurrentHashMap<>();
        int compliant = 0;

        for (int i = 0; i < results.size(); i++) {
            AuditResult r = results.get(i);
            latencies[i] = r.getLatencyNanos();
            if (r.isCompliant()) {
                compliant++;
            } else {
                for (String v : r.getViolations().split(",")) {
                    if (!v.isBlank()) {
                        breakdown.merge(v, 1L, Long::sum);
                    }
                }
            }
        }

        // Persist recent flagged violations for dashboard inspection without slowing down 100k audit
        List<AuditResult> flaggedSample = results.stream()
                .filter(r -> !r.isCompliant())
                .limit(500)
                .toList();
        repository.saveAll(flaggedSample);

        Arrays.sort(latencies);
        double p50 = percentile(latencies, 0.50) / 1_000.0;
        double p95 = percentile(latencies, 0.95) / 1_000.0;
        double p99 = percentile(latencies, 0.99) / 1_000.0;
        double throughput = (count * 1000.0) / batchDurationMs;

        LatencyMetrics metrics = new LatencyMetrics(
                count,
                compliant,
                count - compliant,
                batchDurationMs,
                Math.round(throughput * 100.0) / 100.0,
                round2(p50),
                round2(p95),
                round2(p99),
                breakdown
        );
        latestMetrics.set(metrics);
        printSummary(metrics);
        return metrics;
    }

    public AuditResult auditSingle(Transcript transcript) {
        AuditResult result = ruleEngine.evaluate(transcript);
        return repository.save(result);
    }

    public LatencyMetrics getLatestMetrics() {
        return latestMetrics.get();
    }

    public List<AuditResult> getRecentViolations() {
        return repository.findTop25ByCompliantFalseOrderByAuditedAtDesc();
    }

    private long percentile(long[] sorted, double p) {
        if (sorted.length == 0) return 0;
        int idx = Math.min(sorted.length - 1, (int) Math.ceil(p * sorted.length) - 1);
        return sorted[Math.max(0, idx)];
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private void printSummary(LatencyMetrics m) {
        System.out.println("\n================ YUBI VOICE AUDIT BENCHMARK ================");
        System.out.printf("Total Calls Audited : %,d%n", m.totalAudited());
        System.out.printf("Compliant Calls     : %,d%n", m.compliantCount());
        System.out.printf("Flagged Violations  : %,d%n", m.violationCount());
        System.out.printf("Total Time          : %d ms%n", m.totalDurationMs());
        System.out.printf("Throughput          : %,.2f calls/sec%n", m.throughputCallsPerSec());
        System.out.printf("Latency (us)        : p50=%.2f | p95=%.2f | p99=%.2f%n",
                m.p50Micros(), m.p95Micros(), m.p99Micros());
        System.out.println("Violation Breakdown : " + m.violationBreakdown());
        System.out.println("Dashboard Ready     : http://localhost:8080");
        System.out.println("============================================================\n");
    }
}