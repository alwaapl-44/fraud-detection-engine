package com.fraudengine.alert.dto;

import com.fraudengine.alert.Alert;
import com.fraudengine.alert.AlertSeverity;
import com.fraudengine.alert.AlertStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertResponse(
        Long id,
        Long transactionId,
        Long customerId,
        String customerName,
        BigDecimal amount,
        String currency,
        int riskScore,
        AlertSeverity severity,
        AlertStatus status,
        String triggeredRules,
        String notes,
        String resolvedBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static AlertResponse from(Alert a) {
        return new AlertResponse(
                a.getId(),
                a.getTransaction().getId(),
                a.getTransaction().getCustomer().getId(),
                a.getTransaction().getCustomer().getFullName(),
                a.getTransaction().getAmount(),
                a.getTransaction().getCurrency(),
                a.getTransaction().getRiskScore(),
                a.getSeverity(),
                a.getStatus(),
                a.getTriggeredRules(),
                a.getNotes(),
                a.getResolvedBy(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}
