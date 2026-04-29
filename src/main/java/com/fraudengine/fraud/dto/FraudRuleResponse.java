package com.fraudengine.fraud.dto;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;

import java.math.BigDecimal;

public record FraudRuleResponse(
        Long id,
        String name,
        String description,
        RuleType ruleType,
        int weight,
        BigDecimal threshold,
        Integer windowMinutes,
        boolean enabled
) {
    public static FraudRuleResponse from(FraudRule r) {
        return new FraudRuleResponse(
                r.getId(),
                r.getName(),
                r.getDescription(),
                r.getRuleType(),
                r.getWeight(),
                r.getThreshold(),
                r.getWindowMinutes(),
                r.isEnabled()
        );
    }
}
