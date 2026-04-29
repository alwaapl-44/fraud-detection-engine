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
class NewCountryForCustomerStrategyTest {

    @Mock private TransactionRepository transactionRepository;
    @InjectMocks private NewCountryForCustomerStrategy strategy;

    private Customer customer;
    private FraudRule rule;

    @BeforeEach
    void setUp() {
        customer = TestData.activeCustomer();
        rule = TestData.rule(RuleType.NEW_COUNTRY_FOR_CUSTOMER, 30);
    }

    @Test
    void triggers_when_country_unseen_for_customer() {
        List<Transaction> history = List.of(
                TestData.transaction(customer, new BigDecimal("100"), "US"),
                TestData.transaction(customer, new BigDecimal("100"), "US")
        );
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(history);

        Transaction current = TestData.transaction(customer, new BigDecimal("100"), "BR");

        assertThat(strategy.evaluate(current, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_country_already_seen() {
        List<Transaction> history = List.of(
                TestData.transaction(customer, new BigDecimal("100"), "US"),
                TestData.transaction(customer, new BigDecimal("100"), "BR")
        );
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(history);

        Transaction current = TestData.transaction(customer, new BigDecimal("100"), "BR");

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }

    @Test
    void does_not_trigger_on_first_transaction() {
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(List.of());

        Transaction current = TestData.transaction(customer, new BigDecimal("100"), "BR");

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }
}
