package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Triggers when the transaction's device_id is one the customer has never used before
 * within the configured lookback window (or lifetime if window is null).
 *
 * Skipped if the transaction has no device_id, or the customer has no prior history
 * with a device on file (first device is not a "change").
 */
@Component
@RequiredArgsConstructor
public class DeviceChangeStrategy implements FraudRuleStrategy {

    private final TransactionRepository transactionRepository;

    @Override
    public RuleType ruleType() {
        return RuleType.DEVICE_CHANGE;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        String currentDevice = transaction.getDeviceId();
        if (currentDevice == null || currentDevice.isBlank()) {
            return false;
        }

        Instant lookback = (rule.getWindowMinutes() != null)
                ? transaction.getTimestamp().minus(Duration.ofMinutes(rule.getWindowMinutes()))
                : Instant.EPOCH;

        List<Transaction> history = transactionRepository
                .findAllByCustomerAndTimestampAfter(transaction.getCustomer(), lookback);

        Set<String> knownDevices = history.stream()
                .map(Transaction::getDeviceId)
                .filter(d -> d != null && !d.isBlank())
                .collect(Collectors.toSet());

        if (knownDevices.isEmpty()) {
            return false;
        }
        return !knownDevices.contains(currentDevice);
    }
}
