package com.fraudengine.fraud.strategy;

import com.fraudengine.customer.Customer;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class HighAmountStrategyTest {

    private final HighAmountStrategy strategy = new HighAmountStrategy();

    @Test
    void triggers_when_amount_at_or_above_threshold() {
        Customer customer = TestData.activeCustomer();
        FraudRule rule = TestData.rule(RuleType.HIGH_AMOUNT, 40, new BigDecimal("5000"));

        Transaction at = TestData.transaction(customer, new BigDecimal("5000.00"), "US");
        Transaction over = TestData.transaction(customer, new BigDecimal("9999.00"), "US");

        assertThat(strategy.evaluate(at, rule)).isTrue();
        assertThat(strategy.evaluate(over, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_amount_below_threshold() {
        Customer customer = TestData.activeCustomer();
        FraudRule rule = TestData.rule(RuleType.HIGH_AMOUNT, 40, new BigDecimal("5000"));

        Transaction below = TestData.transaction(customer, new BigDecimal("4999.99"), "US");

        assertThat(strategy.evaluate(below, rule)).isFalse();
    }

    @Test
    void does_not_trigger_when_threshold_missing() {
        Customer customer = TestData.activeCustomer();
        FraudRule rule = TestData.rule(RuleType.HIGH_AMOUNT, 40);

        Transaction tx = TestData.transaction(customer, new BigDecimal("100000"), "US");

        assertThat(strategy.evaluate(tx, rule)).isFalse();
    }

    @Test
    void exposes_correct_rule_type() {
        assertThat(strategy.ruleType()).isEqualTo(RuleType.HIGH_AMOUNT);
    }
}
