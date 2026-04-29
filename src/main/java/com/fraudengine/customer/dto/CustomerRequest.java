package com.fraudengine.customer.dto;

import com.fraudengine.customer.CustomerStatus;
import com.fraudengine.customer.RiskTier;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 128) String fullName,
        @NotBlank @Email @Size(max = 128) String email,
        @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "must be a 2-letter ISO country code") String country,
        CustomerStatus status,
        RiskTier riskTier
) {
}
