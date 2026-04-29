package com.fraudengine.customer.dto;

import com.fraudengine.customer.Customer;
import com.fraudengine.customer.CustomerStatus;
import com.fraudengine.customer.RiskTier;

import java.time.Instant;

public record CustomerResponse(
        Long id,
        String fullName,
        String email,
        String country,
        CustomerStatus status,
        RiskTier riskTier,
        Instant createdAt
) {
    public static CustomerResponse from(Customer c) {
        return new CustomerResponse(
                c.getId(),
                c.getFullName(),
                c.getEmail(),
                c.getCountry(),
                c.getStatus(),
                c.getRiskTier(),
                c.getCreatedAt()
        );
    }
}
