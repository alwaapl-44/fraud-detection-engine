package com.fraudengine.risk;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/risk")
@RequiredArgsConstructor
@Tag(name = "Risk", description = "Aggregate risk summaries across the engine")
public class RiskSummaryController {

    private final RiskSummaryService riskSummaryService;

    @GetMapping("/summary")
    @Operation(summary = "Aggregate risk metrics",
            description = "Returns counts grouped by transaction status, alert status, and severity, along with average and maximum risk scores and the top triggered rules.")
    public RiskSummary summary() {
        return riskSummaryService.build();
    }
}
