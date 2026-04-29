package com.fraudengine.alert;

import com.fraudengine.alert.dto.AlertUpdateRequest;
import com.fraudengine.audit.AuditService;
import com.fraudengine.common.exception.ResourceNotFoundException;
import com.fraudengine.fraud.FraudEvaluationResult;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock private AlertRepository alertRepository;
    @Mock private AuditService auditService;

    @InjectMocks private AlertService alertService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private Transaction txWithId(long id) {
        Transaction tx = TestData.transaction(TestData.activeCustomer(), new BigDecimal("100"), "US");
        tx.setId(id);
        return tx;
    }

    private FraudRule namedRule(String name) {
        FraudRule r = TestData.rule(RuleType.HIGH_AMOUNT, 40);
        r.setName(name);
        return r;
    }

    @Test
    void createAlertFor_assigns_high_severity_at_or_above_80() {
        Transaction tx = txWithId(1L);
        FraudEvaluationResult result = new FraudEvaluationResult(95,
                List.of(namedRule("rule_a"), namedRule("rule_b")));
        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> {
            Alert a = inv.getArgument(0);
            a.setId(123L);
            return a;
        });

        Alert alert = alertService.createAlertFor(tx, result);

        assertThat(alert.getSeverity()).isEqualTo(AlertSeverity.HIGH);
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.NEW);
        assertThat(alert.getTriggeredRules()).isEqualTo("rule_a, rule_b");
        verify(auditService).log(eq("ALERT_CREATED"), eq("Alert"), anyString(), anyString());
    }

    @Test
    void createAlertFor_uses_medium_severity_in_mid_range() {
        Transaction tx = txWithId(1L);
        FraudEvaluationResult result = new FraudEvaluationResult(70, List.of(namedRule("r")));
        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> {
            Alert a = inv.getArgument(0);
            a.setId(123L);
            return a;
        });

        Alert alert = alertService.createAlertFor(tx, result);

        assertThat(alert.getSeverity()).isEqualTo(AlertSeverity.MEDIUM);
    }

    @Test
    void createAlertFor_uses_low_severity_below_65() {
        Transaction tx = txWithId(1L);
        FraudEvaluationResult result = new FraudEvaluationResult(50, List.of(namedRule("r")));
        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> {
            Alert a = inv.getArgument(0);
            a.setId(123L);
            return a;
        });

        Alert alert = alertService.createAlertFor(tx, result);

        assertThat(alert.getSeverity()).isEqualTo(AlertSeverity.LOW);
    }

    @Test
    void update_changes_status_and_records_resolver_for_terminal_status() {
        SecurityContextHolder.setContext(new SecurityContextImpl(
                new TestingAuthenticationToken("alice", null, "ROLE_ANALYST")));

        Alert alert = new Alert();
        alert.setId(7L);
        alert.setStatus(AlertStatus.NEW);
        alert.setTransaction(txWithId(1L));
        alert.setSeverity(AlertSeverity.HIGH);
        when(alertRepository.findById(7L)).thenReturn(Optional.of(alert));

        Alert updated = alertService.update(7L, new AlertUpdateRequest(AlertStatus.RESOLVED, "ok"));

        assertThat(updated.getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(updated.getNotes()).isEqualTo("ok");
        assertThat(updated.getResolvedBy()).isEqualTo("alice");
        verify(auditService).log(eq("ALERT_UPDATED"), eq("Alert"), eq("7"), anyString());
    }

    @Test
    void update_does_not_set_resolver_for_non_terminal_status() {
        Alert alert = new Alert();
        alert.setId(8L);
        alert.setStatus(AlertStatus.NEW);
        alert.setTransaction(txWithId(1L));
        alert.setSeverity(AlertSeverity.MEDIUM);
        when(alertRepository.findById(8L)).thenReturn(Optional.of(alert));

        Alert updated = alertService.update(8L, new AlertUpdateRequest(AlertStatus.IN_REVIEW, null));

        assertThat(updated.getStatus()).isEqualTo(AlertStatus.IN_REVIEW);
        assertThat(updated.getResolvedBy()).isNull();
    }

    @Test
    void get_throws_when_missing() {
        when(alertRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> alertService.get(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Alert");
    }
}
