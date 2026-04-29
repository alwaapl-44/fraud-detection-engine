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
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VelocityStrategyTest {

    @Mock private TransactionRepository transactionRepository;
    @InjectMocks private VelocityStrategy strategy;

    private Customer customer;
    private FraudRule rule;
    private Transaction current;

    @BeforeEach
    void setUp() {
        customer = TestData.activeCustomer();
        rule = TestData.rule(RuleType.VELOCITY, 35, new BigDecimal("5"), 30);
        current = TestData.transaction(customer, new BigDecimal("100"), "US");
    }

    @Test
    void triggers_when_recent_count_meets_threshold() {
        List<Transaction> recent = IntStream.range(0, 5)
                .mapToObj(i -> TestData.transaction(customer, BigDecimal.TEN, "US"))
                .toList();
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(recent);

        assertThat(strategy.evaluate(current, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_recent_count_below_threshold() {
        List<Transaction> recent = IntStream.range(0, 3)
                .mapToObj(i -> TestData.transaction(customer, BigDecimal.TEN, "US"))
                .toList();
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(recent);

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }

    @Test
    void does_not_trigger_when_threshold_or_window_missing() {
        FraudRule noThreshold = TestData.rule(RuleType.VELOCITY, 35);

        assertThat(strategy.evaluate(current, noThreshold)).isFalse();
    }
}
