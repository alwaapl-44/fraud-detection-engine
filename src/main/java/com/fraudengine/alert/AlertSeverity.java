package com.fraudengine.alert;

public enum AlertSeverity {
    LOW,
    MEDIUM,
    HIGH;

    public static AlertSeverity fromScore(int score) {
        if (score >= 80) return HIGH;
        if (score >= 65) return MEDIUM;
        return LOW;
    }
}
