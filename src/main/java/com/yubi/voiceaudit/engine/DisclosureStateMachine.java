package com.yubi.voiceaudit.engine;

import com.yubi.voiceaudit.model.Turn;
import com.yubi.voiceaudit.model.ViolationType;

import java.util.regex.Pattern;

public class DisclosureStateMachine {

    private enum State {
        INIT,
        DISCLOSED,
        ASKED_BEFORE_DISCLOSURE,
        VIOLATED_ORDER
    }

    private static final Pattern DISCLOSURE_PATTERN = Pattern.compile(
            "(?i)\\b(this call is being recorded|call is recorded|recorded for quality|recording this call)\\b"
    );

    private static final Pattern SENSITIVE_QUESTION_PATTERN = Pattern.compile(
            "(?i)\\b(confirm your|verify your|share your|what is your|provide your|date of birth|account number|emi|loan amount|outstanding balance|pan|aadhaar|card)\\b"
    );

    private State state = State.INIT;

    public void processTurn(Turn turn) {
        if (!turn.isAgent() || turn.text() == null) {
            return;
        }
        String text = turn.text();
        boolean hasDisclosure = DISCLOSURE_PATTERN.matcher(text).find();
        boolean asksQuestion = SENSITIVE_QUESTION_PATTERN.matcher(text).find();

        switch (state) {
            case INIT -> {
                if (hasDisclosure) {
                    state = State.DISCLOSED;
                } else if (asksQuestion) {
                    state = State.ASKED_BEFORE_DISCLOSURE;
                }
            }
            case ASKED_BEFORE_DISCLOSURE -> {
                if (hasDisclosure) {
                    state = State.VIOLATED_ORDER;
                }
            }
            case DISCLOSED, VIOLATED_ORDER -> {
                // Terminal states for disclosure ordering
            }
        }
    }

    public ViolationType getViolation() {
        return switch (state) {
            case DISCLOSED -> null;
            case VIOLATED_ORDER -> ViolationType.OUT_OF_ORDER_DISCLOSURE;
            case INIT, ASKED_BEFORE_DISCLOSURE -> ViolationType.MISSING_DISCLOSURE;
        };
    }
}