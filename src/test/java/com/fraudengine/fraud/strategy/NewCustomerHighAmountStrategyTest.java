package com.fraudengine.fraud.strategy;

import com.fraudengine.customer.Customer;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class NewCustomerHighAmountStrategyTest {

    private final NewCustomerHighAmountStrategy strategy = new NewCustomerHighAmountStrategy();
    private final FraudRule rule = TestData.rule(RuleType.NEW_CUSTOMER_HIGH_AMOUNT, 45,
            new BigDecimal("1000"), 60);

    @Test
    void triggers_when_customer_recent_and_amount_high() {
        Customer customer = TestData.activeCustomer();
        customer.setCreatedAt(Instant.now().minus(Duration.ofMinutes(10)));
        Transaction tx = TestData.transaction(customer, new BigDecimal("1500"), "US");

        assertThat(strategy.evaluate(tx, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_customer_too_old() {
        Customer customer = TestData.activeCustomer();
        customer.setCreatedAt(Instant.now().minus(Duration.ofDays(7)));
        Transaction tx = TestData.transaction(customer, new BigDecimal("5000"), "US");

        assertThat(strategy.evaluate(tx, rule)).isFalse();
    }

    @Test
    void does_not_trigger_when_amount_below_threshold() {
        Customer customer = TestData.activeCustomer();
        customer.setCreatedAt(Instant.now().minus(Duration.ofMinutes(5)));
        Transaction tx = TestData.transaction(customer, new BigDecimal("500"), "US");

        assertThat(strategy.evaluate(tx, rule)).isFalse();
    }

    @Test
    void does_not_trigger_when_window_missing() {
        Customer customer = TestData.activeCustomer();
        customer.setCreatedAt(Instant.now());
        FraudRule incomplete = TestData.rule(RuleType.NEW_CUSTOMER_HIGH_AMOUNT, 45,
                new BigDecimal("1000"));
        Transaction tx = TestData.transaction(customer, new BigDecimal("5000"), "US");

        assertThat(strategy.evaluate(tx, incomplete)).isFalse();
    }
}
