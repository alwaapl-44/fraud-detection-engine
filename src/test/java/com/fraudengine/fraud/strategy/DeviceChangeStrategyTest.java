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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceChangeStrategyTest {

    @Mock private TransactionRepository transactionRepository;
    @InjectMocks private DeviceChangeStrategy strategy;

    private Customer customer;
    private FraudRule rule;

    @BeforeEach
    void setUp() {
        customer = TestData.activeCustomer();
        rule = TestData.rule(RuleType.DEVICE_CHANGE, 30);
    }

    @Test
    void triggers_when_device_id_is_new_to_customer() {
        Transaction prior = TestData.transaction(customer, new BigDecimal("50"), "US");
        prior.setDeviceId("known-device");
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(List.of(prior));

        Transaction current = TestData.transaction(customer, new BigDecimal("75"), "US");
        current.setDeviceId("brand-new-device");

        assertThat(strategy.evaluate(current, rule)).isTrue();
    }

    @Test
    void does_not_trigger_when_device_matches_history() {
        Transaction prior = TestData.transaction(customer, new BigDecimal("50"), "US");
        prior.setDeviceId("device-A");
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(List.of(prior));

        Transaction current = TestData.transaction(customer, new BigDecimal("75"), "US");
        current.setDeviceId("device-A");

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }

    @Test
    void does_not_trigger_on_first_known_device() {
        // No history with device IDs → don't accuse a customer of changing devices.
        when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(List.of());

        Transaction current = TestData.transaction(customer, new BigDecimal("75"), "US");
        current.setDeviceId("first-device");

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }

    @Test
    void does_not_trigger_when_current_transaction_has_no_device() {
        lenient().when(transactionRepository.findAllByCustomerAndTimestampAfter(eq(customer), any(Instant.class)))
                .thenReturn(List.of());
        Transaction current = TestData.transaction(customer, new BigDecimal("75"), "US");
        current.setDeviceId(null);

        assertThat(strategy.evaluate(current, rule)).isFalse();
    }
}
