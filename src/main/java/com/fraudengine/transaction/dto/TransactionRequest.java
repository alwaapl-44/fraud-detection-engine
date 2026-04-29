package com.fraudengine.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionRequest(
        @NotNull Long customerId,
        @NotNull @DecimalMin(value = "0.01", message = "must be greater than zero") BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter ISO currency code") String currency,
        @NotBlank @Size(max = 128) String merchant,
        @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "must be a 2-letter ISO country code") String country,
        @Size(max = 64) String ipAddress,
        @Size(max = 128) String deviceId,
        Instant timestamp
) {
}
