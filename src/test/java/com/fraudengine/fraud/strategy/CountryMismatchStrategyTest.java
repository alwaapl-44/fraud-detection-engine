package com.fraudengine.fraud.strategy;

import com.fraudengine.customer.Customer;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.fraud.TestData;
import com.fraudengine.transaction.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CountryMismatchStrategyTest {

    private final CountryMismatchStrategy strategy = new CountryMismatchStrategy();
    private final FraudRule rule = TestData.rule(RuleType.COUNTRY_MISMATCH, 25);

    @Test
    void triggers_when_transaction_country_differs() {
        Customer customer = TestData.activeCustomer();
        Transaction tx = TestData.transaction(customer, new BigDecimal("50"), "BR");

        assertThat(strategy.evaluate(tx, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_countries_match() {
        Customer customer = TestData.activeCustomer();
        Transaction tx = TestData.transaction(customer, new BigDecimal("50"), "US");

        assertThat(strategy.evaluate(tx, rule)).isFalse();
    }

    @Test
    void compares_case_insensitively() {
        Customer customer = TestData.activeCustomer();
        Transaction tx = TestData.transaction(customer, new BigDecimal("50"), "us");

        assertThat(strategy.evaluate(tx, rule)).isFalse();
    }
}
