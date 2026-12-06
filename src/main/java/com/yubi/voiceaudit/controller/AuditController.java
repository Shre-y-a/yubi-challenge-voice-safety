package com.yubi.voiceaudit.controller;

import com.yubi.voiceaudit.model.AuditResult;
import com.yubi.voiceaudit.model.Transcript;
import com.yubi.voiceaudit.service.AuditBatchService;
import com.yubi.voiceaudit.service.LatencyMetrics;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuditController {

    private final AuditBatchService auditBatchService;

    public AuditController(AuditBatchService auditBatchService) {
        this.auditBatchService = auditBatchService;
    }

    @GetMapping("/metrics")
    public Map<String, Object> getMetrics() {
        return Map.of(
                "metrics", auditBatchService.getLatestMetrics(),
                "recentViolations", auditBatchService.getRecentViolations()
        );
    }

    @PostMapping("/audit")
    public AuditResult auditTranscript(@RequestBody Transcript transcript) {
        return auditBatchService.auditSingle(transcript);
    }
}