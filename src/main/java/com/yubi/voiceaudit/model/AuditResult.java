package com.yubi.voiceaudit.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "audit_results")
public class AuditResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String callId;

    @Column(nullable = false)
    private boolean compliant;

    @Column(length = 512)
    private String violations;

    @Column(nullable = false)
    private long latencyNanos;

    @Column(nullable = false)
    private Instant auditedAt;

    protected AuditResult() {
    }

    public AuditResult(String callId, List<ViolationType> violationList, long latencyNanos) {
        this.callId = callId;
        this.compliant = violationList.isEmpty();
        this.violations = violationList.stream()
                .map(Enum::name)
                .distinct()
                .collect(Collectors.joining(","));
        this.latencyNanos = latencyNanos;
        this.auditedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCallId() { return callId; }
    public boolean isCompliant() { return compliant; }
    public String getViolations() { return violations; }
    public long getLatencyNanos() { return latencyNanos; }
    public Instant getAuditedAt() { return auditedAt; }
}