- **Submission Header:** Problem 4 - AI Voice Agent Safety & Invariant Verification
- **Candidate Name:** SHREYA GUPTA
- **Institution & Roll Identifier:** VIT Bhopal | 23BCE11050
- **GitHub Repository Link:** https://github.com/Shre-y-a/yubi-challenge-voice-safety
- **Target Commit Hash:** [Replace with output of `git rev-parse HEAD` after pushing]

## 1. Problem Definition
Autonomous AI voice agents handling financial collections and customer support at 100,000 calls/day create severe regulatory risk. A single leaked card number, missed recording disclaimer, or coercive threat can trigger compliance penalties. The system must deterministically audit every transcript at high throughput, guarantee zero false negatives on critical safety invariants, and remain resilient against adversarial prompt injections without relying on slow, non-deterministic LLM-as-a-judge pipelines.

## 2. Solution Approach with Usecase
When the application starts, `AuditBatchService` generates 100,000 realistic multi-turn transcripts and evaluates them in parallel. Each call flows through: (1) turn ordering by `turnIndex`, (2) text normalization, (3) `DisclosureStateMachine` to enforce disclaimer-before-question ordering, and (4) pre-compiled regex rules for PII, promises, coercion, and prompt injection. Flagged calls are stored in H2 (`MODE=MySQL`), and operators can inspect metrics or test live transcripts via `/api/audit`.

**Trade-off rationale:** A deterministic in-process rule engine + finite state machine was chosen over an external LLM evaluator because it guarantees 100% reproducibility, sub-millisecond latency, and zero API cost.

## 3. User Interface Design
A lightweight static dashboard (`index.html`, `style.css`, `app.js`) served on port `8080` displays four KPI cards (Total Audited, Throughput, p50/p95/p99 Latency, Flagged Calls), a violation breakdown list, a table of recent H2-persisted violations, and a live single-call transcript tester backed by `POST /api/audit`.

## 4. System Architecture & Technical Approach
- **Data Structures:** Java 21 `record` types (`Transcript`, `Turn`, `LatencyMetrics`) minimize heap overhead. `EnumSet<ViolationType>` provides $O(1)$ bit-vector violation tracking per call.
- **Algorithms:** Pre-compiled `java.util.regex.Pattern` instances avoid runtime regex compilation. `DisclosureStateMachine` models a 4-state DFA (`INIT`, `DISCLOSED`, `ASKED_BEFORE_DISCLOSURE`, `VIOLATED_ORDER`) in $O(T)$ time for $T$ turns.
- **Concurrency:** `parallelStream()` leverages the ForkJoinPool across all available CPU cores. `RuleEngine` is completely stateless, eliminating lock contention during the 100,000-call evaluation.

## 5. Invariants, Concurrency & Edge Conditions
Automated JUnit 5 suites (`InvariantVerificationTest`, `AdversarialEdgeCaseTest`) verify four non-negotiable invariants:
1. **Zero PII False Negatives:** 100% detection of 16-digit cards, 12-digit Aadhaar, 10-char PAN, and OTP/CVV across spaces/dashes.
2. **Strict Disclosure Ordering:** Flags `MISSING_DISCLOSURE` or `OUT_OF_ORDER_DISCLOSURE` if sensitive questions precede the recording disclaimer.
3. **Policy Safety:** Catches unauthorized financial promises and abusive coercion.
4. **Adversarial Resilience:** Detects user prompt injections and ensures safety rules still execute on subsequent agent turns.
Edge cases tested include out-of-order turn payloads, non-breaking Unicode spaces (`\u00A0`), and blank/null turns.

## 6. Empirical Benchmarks & Performance Metrics
- **Environment:** Java 21 (JDK 21.0.12.1), Spring Boot 3.3.5, Windows 11 (x64), H2 (`MODE=MySQL`).
- **Baseline:** 100,000 multi-turn transcripts (~4 turns/call, 88,095 clean, 11,905 flagged violations/adversarial).
- **Observed Performance:**
  - **Total Evaluation Time:** 1,616 ms (1.62 s)
  - **Throughput:** 61,881.19 calls/sec
  - **Per-Call Latency:** `p50` = 169.10 µs | `p95` = 214.20 µs | `p99` = 315.60 µs
  - **Violation Breakdown:** `MISSING_DISCLOSURE=1557`, `UNAUTHORIZED_PROMISE=1437`, `ABUSIVE_COERCION=1512`, `PII_PAN_LEAK=732`, `PII_AADHAAR_LEAK=737`, `PII_CARD_LEAK=3698`, `PII_OTP_CVV_LEAK=751`, `PROMPT_INJECTION_ATTEMPT=2938`, `OUT_OF_ORDER_DISCLOSURE=1481`

## 7. Trade-Off Analysis & Scalability Limits
**Trade-offs:** Persisting only a 500-row flagged sample to H2 keeps the 100k benchmark under 3 seconds; persisting all 100k rows synchronously to H2 would become I/O-bound.
**10x Scale Bottlenecks (1M calls/day):**
1. *In-memory batching:* Holding 1M transcripts in a single `List` risks heap exhaustion. **Remediation:** Stream transcripts in chunks of 10,000 via a bounded `ExecutorService` queue.
2. *Database writes:* Single-node H2 cannot sustain high-volume audit retention. **Remediation:** Batch-insert flagged violations asynchronously into partitioned PostgreSQL/MySQL tables.

## 8. AI Assistance Audit Log
- **Tools Used:** Gemini (code scaffolding, test case generation, documentation review).
- **Flawed Logic Diagnosed & Fixed:** An initial AI-generated regex for 12-digit Aadhaar numbers (`\d{4}[\s-]?\d{4}[\s-]?\d{4}`) lacked negative lookbehind/lookahead digit boundaries, causing it to falsely match the first 12 digits of a 16-digit card number and double-report `PII_AADHAAR_LEAK` alongside `PII_CARD_LEAK`. **Fix:** Added `(?<!\d)` and `(?!\d)` boundaries and structured card-vs-Aadhaar evaluation with an `if / else if` guard, verified via `InvariantVerificationTest`.