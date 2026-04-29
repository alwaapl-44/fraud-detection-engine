package com.fraudengine.transaction;

import com.fraudengine.alert.AlertService;
import com.fraudengine.audit.AuditService;
import com.fraudengine.common.exception.ResourceNotFoundException;
import com.fraudengine.customer.Customer;
import com.fraudengine.customer.CustomerRepository;
import com.fraudengine.fraud.FraudEvaluationResult;
import com.fraudengine.fraud.FraudEvaluator;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.dto.TransactionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private FraudEvaluator fraudEvaluator;
    @Mock private AlertService alertService;
    @Mock private AuditService auditService;

    @InjectMocks private TransactionService transactionService;

    private Customer customer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(transactionService, "alertThreshold", 50);
        customer = TestData.activeCustomer();
        // lenient: the "customer not found" path uses a different id and never reaches save
        lenient().when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        lenient().when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction t = inv.getArgument(0);
            t.setId(42L);
            return t;
        });
    }

    private TransactionRequest request(BigDecimal amount, String country) {
        return new TransactionRequest(1L, amount, "USD", "Test Store", country, null, null, null);
    }

    @Test
    void approves_when_score_below_threshold() {
        when(fraudEvaluator.evaluate(any(Transaction.class)))
                .thenReturn(new FraudEvaluationResult(20, List.of()));

        Transaction saved = transactionService.ingest(request(new BigDecimal("100"), "US"));

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(saved.getRiskScore()).isEqualTo(20);
        verify(alertService, never()).createAlertFor(any(), any());
        verify(auditService).log(eq("TRANSACTION_INGESTED"), eq("Transaction"), anyString(), anyString());
    }

    @Test
    void flags_and_creates_alert_when_score_meets_threshold() {
        when(fraudEvaluator.evaluate(any(Transaction.class)))
                .thenReturn(new FraudEvaluationResult(65, List.of()));

        Transaction saved = transactionService.ingest(request(new BigDecimal("100"), "US"));

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.FLAGGED);
        assertThat(saved.getRiskScore()).isEqualTo(65);
        verify(alertService).createAlertFor(eq(saved), any(FraudEvaluationResult.class));
    }

    @Test
    void rejects_at_high_severity_threshold() {
        when(fraudEvaluator.evaluate(any(Transaction.class)))
                .thenReturn(new FraudEvaluationResult(85, List.of()));

        Transaction saved = transactionService.ingest(request(new BigDecimal("100"), "US"));

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.REJECTED);
        verify(alertService).createAlertFor(eq(saved), any(FraudEvaluationResult.class));
    }

    @Test
    void records_evaluations_after_save() {
        FraudEvaluationResult result = new FraudEvaluationResult(20, List.of());
        when(fraudEvaluator.evaluate(any(Transaction.class))).thenReturn(result);

        Transaction saved = transactionService.ingest(request(new BigDecimal("100"), "US"));

        verify(fraudEvaluator).recordTriggered(saved, result);
    }

    @Test
    void throws_when_customer_not_found() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());
        TransactionRequest req = new TransactionRequest(99L, new BigDecimal("10"), "USD",
                "Test", "US", null, null, null);

        assertThatThrownBy(() -> transactionService.ingest(req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer");
    }
}
