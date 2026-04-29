package com.fraudengine.fraud;

import com.fraudengine.fraud.dto.FraudRuleRequest;
import com.fraudengine.fraud.dto.FraudRuleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
@Tag(name = "Fraud Rules", description = "Fraud rule configuration (admin only)")
public class FraudRuleController {

    private final FraudRuleService fraudRuleService;

    @GetMapping
    @Operation(summary = "List all fraud rules")
    public List<FraudRuleResponse> list() {
        return fraudRuleService.list().stream().map(FraudRuleResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a rule by id")
    public FraudRuleResponse get(@PathVariable Long id) {
        return FraudRuleResponse.from(fraudRuleService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a new rule")
    public ResponseEntity<FraudRuleResponse> create(@Valid @RequestBody FraudRuleRequest request) {
        FraudRule created = fraudRuleService.create(request);
        return ResponseEntity.created(URI.create("/api/rules/" + created.getId()))
                .body(FraudRuleResponse.from(created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing rule (weight, threshold, enabled, etc.)")
    public FraudRuleResponse update(@PathVariable Long id, @Valid @RequestBody FraudRuleRequest request) {
        return FraudRuleResponse.from(fraudRuleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a rule")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        fraudRuleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
