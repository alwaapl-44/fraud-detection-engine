package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class VelocityStrategy implements FraudRuleStrategy {

    private final TransactionRepository transactionRepository;

    @Override
    public RuleType ruleType() {
        return RuleType.VELOCITY;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        if (rule.getThreshold() == null || rule.getWindowMinutes() == null) {
            return false;
        }
        int maxCount = rule.getThreshold().intValue();
        Instant windowStart = transaction.getTimestamp().minus(Duration.ofMinutes(rule.getWindowMinutes()));
        long recentCount = transactionRepository
                .findAllByCustomerAndTimestampAfter(transaction.getCustomer(), windowStart)
                .size();
        return recentCount >= maxCount;
    }
}
