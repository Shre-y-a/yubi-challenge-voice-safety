package com.yubi.voiceaudit.repository;

import com.yubi.voiceaudit.model.AuditResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditResultRepository extends JpaRepository<AuditResult, Long> {
    List<AuditResult> findTop25ByCompliantFalseOrderByAuditedAtDesc();
}