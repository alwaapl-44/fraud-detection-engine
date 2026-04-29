package com.fraudengine.alert.dto;

import com.fraudengine.alert.AlertStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AlertUpdateRequest(
        @NotNull AlertStatus status,
        @Size(max = 1024) String notes
) {
}
