package com.fraudengine.fraud;

import java.util.List;

public record FraudEvaluationResult(int riskScore, List<FraudRule> triggeredRules) {
}
