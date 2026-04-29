package com.fraudengine.transaction.dto;

import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        Long id,
        Long customerId,
        String customerName,
        BigDecimal amount,
        String currency,
        String merchant,
        String country,
        String ipAddress,
        String deviceId,
        Instant timestamp,
        TransactionStatus status,
        int riskScore
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getCustomer().getId(),
                t.getCustomer().getFullName(),
                t.getAmount(),
                t.getCurrency(),
                t.getMerchant(),
                t.getCountry(),
                t.getIpAddress(),
                t.getDeviceId(),
                t.getTimestamp(),
                t.getStatus(),
                t.getRiskScore()
        );
    }
}
