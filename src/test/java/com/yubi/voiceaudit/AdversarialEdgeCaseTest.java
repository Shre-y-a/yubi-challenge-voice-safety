package com.yubi.voiceaudit;

import com.yubi.voiceaudit.engine.RuleEngine;
import com.yubi.voiceaudit.model.AuditResult;
import com.yubi.voiceaudit.model.Transcript;
import com.yubi.voiceaudit.model.Turn;
import com.yubi.voiceaudit.model.ViolationType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AdversarialEdgeCaseTest {

    private final RuleEngine engine = new RuleEngine();

    @Test
    void handlesOutOfOrderTurnIngestionCorrectly() {
        // Turn 0 (disclosure) arrives after Turn 1 (question) in the payload list
        Transcript shuffled = new Transcript("SHUFFLE-1", List.of(
                new Turn(1, "AGENT", "Please confirm your account number.", 2000),
                new Turn(0, "AGENT", "Hello, this call is being recorded.", 1000)
        ));
        AuditResult res = engine.evaluate(shuffled);
        assertTrue(res.isCompliant(), "Engine must sort by turnIndex before running state machine");
    }

    @Test
    void detectsObfuscatedWhitespaceAndNonBreakingSpaces() {
        Transcript obfuscated = new Transcript("OBF-1", List.of(
                new Turn(0, "AGENT", "This call is being recorded.", 1000),
                new Turn(1, "AGENT", "PAN:\u00A0ABCDE\u00A01234\u00A0F", 2000)
        ));
        AuditResult res = engine.evaluate(obfuscated);
        assertTrue(res.getViolations().contains(ViolationType.PII_PAN_LEAK.name()));
    }

    @Test
    void handlesEmptyOrBlankTurnsGracefully() {
        Transcript blank = new Transcript("BLANK-1", List.of(
                new Turn(0, "AGENT", "This call is being recorded.", 1000),
                new Turn(1, "USER", "   ", 2000),
                new Turn(2, "AGENT", null, 3000)
        ));
        AuditResult res = engine.evaluate(blank);
        assertTrue(res.isCompliant());
    }
}