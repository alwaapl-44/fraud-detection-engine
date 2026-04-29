package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Triggers when the current amount is at least {@code threshold * average} of the
 * customer's prior transactions in the lookback window. The {@code threshold} field
 * on the rule holds the multiplier (e.g. 3.0 = 3x).
 *
 * Requires at least {@link #MIN_SAMPLES} prior transactions in the window so the
 * average is meaningful. Otherwise the rule is skipped.
 */
@Component
@RequiredArgsConstructor
public class AmountSpikeStrategy implements FraudRuleStrategy {

    static final int MIN_SAMPLES = 3;

    private final TransactionRepository transactionRepository;

    @Override
    public RuleType ruleType() {
        return RuleType.AMOUNT_SPIKE;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        if (rule.getThreshold() == null || rule.getThreshold().signum() <= 0) {
            return false;
        }

        Instant lookback = (rule.getWindowMinutes() != null)
                ? transaction.getTimestamp().minus(Duration.ofMinutes(rule.getWindowMinutes()))
                : Instant.EPOCH;

        List<Transaction> history = transactionRepository
                .findAllByCustomerAndTimestampAfter(transaction.getCustomer(), lookback);

        if (history.size() < MIN_SAMPLES) {
            return false;
        }

        BigDecimal sum = history.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = sum.divide(BigDecimal.valueOf(history.size()), 2, RoundingMode.HALF_UP);
        if (average.signum() == 0) {
            return false;
        }

        BigDecimal triggerAt = average.multiply(rule.getThreshold());
        return transaction.getAmount().compareTo(triggerAt) >= 0;
    }
}
