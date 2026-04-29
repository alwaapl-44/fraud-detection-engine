package com.fraudengine.risk;

import com.fraudengine.fraud.RuleType;

public record RuleTriggerCount(String ruleName, RuleType ruleType, long count) {
}
