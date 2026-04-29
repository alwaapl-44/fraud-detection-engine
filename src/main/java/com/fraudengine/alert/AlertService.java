package com.fraudengine.alert;

import com.fraudengine.alert.dto.AlertUpdateRequest;
import com.fraudengine.audit.AuditService;
import com.fraudengine.common.exception.ResourceNotFoundException;
import com.fraudengine.fraud.FraudEvaluationResult;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.transaction.Transaction;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final AuditService auditService;

    @Transactional
    public Alert createAlertFor(Transaction transaction, FraudEvaluationResult evaluation) {
        Alert alert = new Alert();
        alert.setTransaction(transaction);
        alert.setSeverity(AlertSeverity.fromScore(evaluation.riskScore()));
        alert.setStatus(AlertStatus.NEW);
        alert.setTriggeredRules(evaluation.triggeredRules().stream()
                .map(FraudRule::getName)
                .collect(Collectors.joining(", ")));
        Alert saved = alertRepository.save(alert);
        auditService.log("ALERT_CREATED", "Alert", saved.getId().toString(),
                "severity=" + saved.getSeverity());
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<Alert> list(Pageable pageable) {
        return alertRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Alert> listByStatus(AlertStatus status, Pageable pageable) {
        return alertRepository.findAllByStatusOrderByCreatedAtDesc(status, pageable);
    }

    @Transactional(readOnly = true)
    public Alert get(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert", id));
    }

    @Transactional(readOnly = true)
    public List<Alert> recent() {
        return alertRepository.findTop10ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public long countOpen() {
        return alertRepository.countByStatus(AlertStatus.NEW)
                + alertRepository.countByStatus(AlertStatus.IN_REVIEW);
    }

    @Transactional
    public Alert update(Long id, AlertUpdateRequest request) {
        Alert alert = get(id);
        alert.setStatus(request.status());
        if (request.notes() != null) {
            alert.setNotes(request.notes());
        }
        alert.setUpdatedAt(Instant.now());
        if (request.status() == AlertStatus.RESOLVED || request.status() == AlertStatus.FALSE_POSITIVE) {
            alert.setResolvedBy(currentUsername());
        }
        auditService.log("ALERT_UPDATED", "Alert", id.toString(), "status=" + request.status());
        return alert;
    }

    private String currentUsername() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }
}
