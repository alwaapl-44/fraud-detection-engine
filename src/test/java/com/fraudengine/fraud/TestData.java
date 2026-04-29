package com.fraudengine.fraud;

import com.fraudengine.customer.Customer;
import com.fraudengine.customer.CustomerStatus;
import com.fraudengine.customer.RiskTier;
import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/** Shared test fixture builders. */
public final class TestData {

    private TestData() {}

    public static Customer customer(long id, String country, CustomerStatus status) {
        Customer c = new Customer();
        c.setId(id);
        c.setFullName("Customer " + id);
        c.setEmail("c" + id + "@example.com");
        c.setCountry(country);
        c.setStatus(status);
        c.setRiskTier(RiskTier.LOW);
        c.setCreatedAt(Instant.now().minus(Duration.ofDays(365)));
        return c;
    }

    public static Customer activeCustomer() {
        return customer(1L, "US", CustomerStatus.ACTIVE);
    }

    public static Transaction transaction(Customer customer, BigDecimal amount, String country) {
        Transaction t = new Transaction();
        t.setCustomer(customer);
        t.setAmount(amount);
        t.setCurrency("USD");
        t.setMerchant("Acme Store");
        t.setCountry(country);
        t.setTimestamp(Instant.now());
        t.setStatus(TransactionStatus.PENDING);
        return t;
    }

    public static FraudRule rule(RuleType type, int weight) {
        FraudRule r = new FraudRule();
        r.setName(type.name().toLowerCase() + "_test");
        r.setRuleType(type);
        r.setWeight(weight);
        r.setEnabled(true);
        return r;
    }

    public static FraudRule rule(RuleType type, int weight, BigDecimal threshold) {
        FraudRule r = rule(type, weight);
        r.setThreshold(threshold);
        return r;
    }

    public static FraudRule rule(RuleType type, int weight, BigDecimal threshold, Integer windowMinutes) {
        FraudRule r = rule(type, weight, threshold);
        r.setWindowMinutes(windowMinutes);
        return r;
    }
}
