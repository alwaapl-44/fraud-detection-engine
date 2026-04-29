package com.fraudengine.fraud.strategy;

import com.fraudengine.customer.Customer;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AmountSpikeStrategyTest {

    @Mock private TransactionRepository transactionRepository;
    @InjectMocks private AmountSpikeStrategy strategy;

    private Customer customer;
    private FraudRule rule;

    @BeforeEach
    void setUp() {
        customer = TestData.activeCustomer();
        // 3x average, lifetime window
        rule = TestData.rule(RuleType.AMOUNT_SPIKE, 35, new BigDecimal("3"));
    }

    @Test
    void triggers_when_amount_meets_multiplier_of_average() {
        // history avg = 100, threshold = 3x = 300, current = 350 → trigger
        List<Transaction> history = List.of(
                TestData.transaction(customer, new BigDecimal("90"), "US"),
                TestData.transaction(customer, new BigDecimal("100"), "US"),
                TestData.transaction(customer, new BigDecimal("110"), "US")
        );
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(history);

        Transaction current = TestData.transaction(customer, new BigDecimal("350"), "US");

        assertThat(strategy.evaluate(current, rule)).isTrue();
    }

    @Test
    void does_not_trigger_below_multiplier() {
        List<Transaction> history = List.of(
                TestData.transaction(customer, new BigDecimal("100"), "US"),
                TestData.transaction(customer, new BigDecimal("100"), "US"),
                TestData.transaction(customer, new BigDecimal("100"), "US")
        );
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(history);

        Transaction current = TestData.transaction(customer, new BigDecimal("250"), "US");

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }

    @Test
    void does_not_trigger_with_insufficient_history() {
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(List.of(TestData.transaction(customer, new BigDecimal("10"), "US")));

        Transaction current = TestData.transaction(customer, new BigDecimal("10000"), "US");

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }

    @Test
    void does_not_trigger_when_threshold_missing_or_zero() {
        FraudRule noThreshold = TestData.rule(RuleType.AMOUNT_SPIKE, 35);
        FraudRule zero = TestData.rule(RuleType.AMOUNT_SPIKE, 35, BigDecimal.ZERO);

        Transaction current = TestData.transaction(customer, new BigDecimal("9999"), "US");

        assertThat(strategy.evaluate(current, noThreshold)).isFalse();
        assertThat(strategy.evaluate(current, zero)).isFalse();
    }
}
