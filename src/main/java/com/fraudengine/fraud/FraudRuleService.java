package com.fraudengine.fraud;

import com.fraudengine.audit.AuditService;
import com.fraudengine.common.exception.ResourceNotFoundException;
import com.fraudengine.fraud.dto.FraudRuleRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FraudRuleService {

    private final FraudRuleRepository fraudRuleRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<FraudRule> list() {
        return fraudRuleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public FraudRule get(Long id) {
        return fraudRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FraudRule", id));
    }

    @Transactional
    public FraudRule create(FraudRuleRequest request) {
        if (fraudRuleRepository.existsByName(request.name())) {
            throw new IllegalArgumentException("Rule name already exists: " + request.name());
        }
        FraudRule rule = new FraudRule();
        applyRequest(rule, request);
        FraudRule saved = fraudRuleRepository.save(rule);
        auditService.log("RULE_CREATED", "FraudRule", saved.getId().toString(), "name=" + saved.getName());
        return saved;
    }

    @Transactional
    public FraudRule update(Long id, FraudRuleRequest request) {
        FraudRule rule = get(id);
        applyRequest(rule, request);
        auditService.log("RULE_UPDATED", "FraudRule", id.toString(), "name=" + rule.getName());
        return rule;
    }

    @Transactional
    public void delete(Long id) {
        FraudRule rule = get(id);
        fraudRuleRepository.delete(rule);
        auditService.log("RULE_DELETED", "FraudRule", id.toString(), "name=" + rule.getName());
    }

    private void applyRequest(FraudRule rule, FraudRuleRequest request) {
        rule.setName(request.name());
        rule.setDescription(request.description());
        rule.setRuleType(request.ruleType());
        rule.setWeight(request.weight());
        rule.setThreshold(request.threshold());
        rule.setWindowMinutes(request.windowMinutes());
        if (request.enabled() != null) {
            rule.setEnabled(request.enabled());
        }
    }
}
