# Yubi Challenge: AI Voice Agent Safety & Invariant Verification

A deterministic Java 21 + Spring Boot 3 compliance engine that audits **100,000 AI voice agent call transcripts** in parallel, verifies non-negotiable safety invariants, and exposes latency metrics (`p50`, `p95`, `p99`) on a lightweight dashboard.

## Architectural Execution Flow
1. **Startup (`CommandLineRunner`)**: `TranscriptGenerator` dynamically creates 100,000 randomized multi-turn transcripts (clean, PII leaks, disclosure violations, coercion/promises, and adversarial prompt injections).
2. **Parallel Audit (`AuditBatchService`)**: Java `parallelStream()` evaluates all 100,000 transcripts concurrently through `RuleEngine` (pre-compiled `Pattern` regexes + `DisclosureStateMachine`).
3. **Persistence & Telemetry**: Computes throughput and `p50`/`p95`/`p99` latencies, prints the benchmark summary to `stdout`, persists a flagged sample to H2 (`MODE=MySQL`), and serves the live dashboard on port `8080`.

## One-Command Run (< 3 Minutes)
Ensure Maven Wrapper files (`mvnw`, `.mvn/`) are present (run `mvn -N wrapper:wrapper` once if needed), then run:

```bash
docker build -t yubi-voice-audit . && docker run --rm -p 8080:8080 yubi-voice-audit