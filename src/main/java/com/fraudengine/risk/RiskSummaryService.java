package com.fraudengine.risk;

import com.fraudengine.alert.AlertRepository;
import com.fraudengine.alert.AlertSeverity;
import com.fraudengine.alert.AlertStatus;
import com.fraudengine.fraud.RuleEvaluationRepository;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.TransactionRepository;
import com.fraudengine.transaction.TransactionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RiskSummaryService {

    private static final int TOP_RULES_LIMIT = 5;

    private final TransactionRepository transactionRepository;
    private final AlertRepository alertRepository;
    private final RuleEvaluationRepository ruleEvaluationRepository;

    @Transactional(readOnly = true)
    public RiskSummary build() {
        Map<TransactionStatus, Long> txByStatus = new EnumMap<>(TransactionStatus.class);
        for (TransactionStatus s : TransactionStatus.values()) {
            txByStatus.put(s, transactionRepository.countByStatus(s));
        }

        Map<AlertStatus, Long> alertByStatus = new EnumMap<>(AlertStatus.class);
        for (AlertStatus s : AlertStatus.values()) {
            alertByStatus.put(s, alertRepository.countByStatus(s));
        }

        Map<AlertSeverity, Long> alertBySeverity = new EnumMap<>(AlertSeverity.class);
        for (AlertSeverity s : AlertSeverity.values()) {
            alertBySeverity.put(s, alertRepository.countBySeverity(s));
        }

        long openAlerts = alertByStatus.getOrDefault(AlertStatus.NEW, 0L)
                + alertByStatus.getOrDefault(AlertStatus.IN_REVIEW, 0L);

        Double avg = transactionRepository.findAverageRiskScore();
        BigDecimal averageRiskScore = (avg == null)
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
        int maxRiskScore = transactionRepository.findMaxRiskScore();

        List<RuleTriggerCount> topRules = ruleEvaluationRepository
                .findTopTriggeredRules(PageRequest.of(0, TOP_RULES_LIMIT))
                .stream()
                .map(row -> new RuleTriggerCount(
                        (String) row[0],
                        (RuleType) row[1],
                        ((Number) row[2]).longValue()))
                .toList();

        return new RiskSummary(
                transactionRepository.count(),
                txByStatus,
                alertRepository.count(),
                alertByStatus,
                alertBySeverity,
                openAlerts,
                averageRiskScore,
                maxRiskScore,
                topRules
        );
    }
}
