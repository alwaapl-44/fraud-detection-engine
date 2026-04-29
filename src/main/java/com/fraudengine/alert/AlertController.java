package com.fraudengine.alert;

import com.fraudengine.alert.dto.AlertResponse;
import com.fraudengine.alert.dto.AlertUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
@Tag(name = "Alerts", description = "Fraud alerts triage")
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    @Operation(summary = "List alerts", description = "Paginated, newest first. Optional status filter (NEW, IN_REVIEW, RESOLVED, FALSE_POSITIVE).")
    public Page<AlertResponse> list(
            @RequestParam(required = false) AlertStatus status,
            @PageableDefault(size = 25) Pageable pageable) {
        Page<Alert> page = (status == null)
                ? alertService.list(pageable)
                : alertService.listByStatus(status, pageable);
        return page.map(AlertResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an alert by id")
    public AlertResponse get(@PathVariable Long id) {
        return AlertResponse.from(alertService.get(id));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update alert status and notes",
            description = "Used by analysts to triage. Setting RESOLVED or FALSE_POSITIVE records the current user as the resolver.")
    public AlertResponse update(@PathVariable Long id, @Valid @RequestBody AlertUpdateRequest request) {
        return AlertResponse.from(alertService.update(id, request));
    }
}
