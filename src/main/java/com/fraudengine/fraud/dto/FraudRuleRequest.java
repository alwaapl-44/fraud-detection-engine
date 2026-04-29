package com.fraudengine.fraud.dto;

import com.fraudengine.fraud.RuleType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record FraudRuleRequest(
        @NotBlank @Size(max = 64) String name,
        @Size(max = 256) String description,
        @NotNull RuleType ruleType,
        @Min(0) @Max(100) int weight,
        BigDecimal threshold,
        Integer windowMinutes,
        Boolean enabled
) {
}
