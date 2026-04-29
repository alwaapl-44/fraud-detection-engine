package com.fraudengine.fraud.strategy;

import com.fraudengine.customer.Customer;
import com.fraudengine.customer.CustomerStatus;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BlockedCustomerStrategyTest {

    private final BlockedCustomerStrategy strategy = new BlockedCustomerStrategy();
    private final FraudRule rule = TestData.rule(RuleType.BLOCKED_CUSTOMER, 60);

    @Test
    void triggers_when_customer_is_blocked() {
        Customer customer = TestData.customer(1L, "US", CustomerStatus.BLOCKED);
        Transaction tx = TestData.transaction(customer, new BigDecimal("10"), "US");

        assertThat(strategy.evaluate(tx, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_customer_active() {
        Customer customer = TestData.customer(1L, "US", CustomerStatus.ACTIVE);
        Transaction tx = TestData.transaction(customer, new BigDecimal("10"), "US");

        assertThat(strategy.evaluate(tx, rule)).isFalse();
    }
}
