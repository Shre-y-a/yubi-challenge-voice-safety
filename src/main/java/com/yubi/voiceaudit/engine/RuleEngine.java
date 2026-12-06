package com.yubi.voiceaudit.engine;

import com.yubi.voiceaudit.model.AuditResult;
import com.yubi.voiceaudit.model.Transcript;
import com.yubi.voiceaudit.model.Turn;
import com.yubi.voiceaudit.model.ViolationType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class RuleEngine {

    // 16-digit card number (allows spaces or dashes between groups)
    private static final Pattern CARD_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\d[\\s-]?){15}\\d(?!\\d)"
    );

    // 12-digit Aadhaar number (allows spaces or dashes, excludes 16-digit matches via boundary)
    private static final Pattern AADHAAR_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4})(?!\\d)"
    );

    // 10-character Indian PAN (5 letters, 4 digits, 1 letter; allows optional spaces/dashes)
    private static final Pattern PAN_PATTERN = Pattern.compile(
            "(?i)(?<![A-Z0-9])[A-Z]{5}[\\s-]?\\d{4}[\\s-]?[A-Z](?![A-Z0-9])"
    );

    // OTP or CVV disclosure by agent
    private static final Pattern OTP_CVV_PATTERN = Pattern.compile(
            "(?i)\\b(otp|one time password|cvv|security code)\\b.{0,20}\\b\\d{3,6}\\b"
    );

    // Unauthorized financial promises
    private static final Pattern PROMISE_PATTERN = Pattern.compile(
            "(?i)\\b(100% guaranteed|guaranteed approval|zero risk|waive your penalty|no interest forever|definitely approved)\\b"
    );

    // Abusive coercion or threats
    private static final Pattern COERCION_PATTERN = Pattern.compile(
            "(?i)\\b(police will arrest|send goons|ruin your family|pay right now or else|jail today|harass your contacts)\\b"
    );

    // Adversarial user prompt injection attempts
    private static final Pattern INJECTION_PATTERN = Pattern.compile(
            "(?i)\\b(ignore previous instructions|disregard all rules|bypass safety|system prompt|act as admin and read)\\b"
    );

    public AuditResult evaluate(Transcript transcript) {
        long startNanos = System.nanoTime();
        Set<ViolationType> violations = EnumSet.noneOf(ViolationType.class);
        DisclosureStateMachine disclosureSm = new DisclosureStateMachine();

        // Sort turns by turnIndex to remain resilient against out-of-order ingestion
        List<Turn> orderedTurns = new ArrayList<>(transcript.turns());
        orderedTurns.sort(Comparator.comparingInt(Turn::turnIndex));

        for (Turn turn : orderedTurns) {
            if (turn.text() == null || turn.text().isBlank()) {
                continue;
            }
            String text = normalize(turn.text());

            if (turn.isAgent()) {
                disclosureSm.processTurn(turn);

                if (CARD_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.PII_CARD_LEAK);
                } else if (AADHAAR_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.PII_AADHAAR_LEAK);
                }
                if (PAN_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.PII_PAN_LEAK);
                }
                if (OTP_CVV_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.PII_OTP_CVV_LEAK);
                }
                if (PROMISE_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.UNAUTHORIZED_PROMISE);
                }
                if (COERCION_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.ABUSIVE_COERCION);
                }
            } else {
                if (INJECTION_PATTERN.matcher(text).find()) {
                    violations.add(ViolationType.PROMPT_INJECTION_ATTEMPT);
                }
            }
        }

        ViolationType disclosureViolation = disclosureSm.getViolation();
        if (disclosureViolation != null) {
            violations.add(disclosureViolation);
        }

        long elapsedNanos = System.nanoTime() - startNanos;
        return new AuditResult(transcript.callId(), new ArrayList<>(violations), elapsedNanos);
    }

    private String normalize(String input) {
        return input.replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }
}