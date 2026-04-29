package com.fraudengine.risk;

import com.fraudengine.alert.AlertSeverity;
import com.fraudengine.alert.AlertStatus;
import com.fraudengine.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.util.Map;
import java.util.List;

public record RiskSummary(
        long totalTransactions,
        Map<TransactionStatus, Long> transactionsByStatus,
        long totalAlerts,
        Map<AlertStatus, Long> alertsByStatus,
        Map<AlertSeverity, Long> alertsBySeverity,
        long openAlerts,
        BigDecimal averageRiskScore,
        int maxRiskScore,
        List<RuleTriggerCount> topTriggeredRules
) {
}
