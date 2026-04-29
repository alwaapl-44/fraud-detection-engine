package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class NewCustomerHighAmountStrategy implements FraudRuleStrategy {

    @Override
    public RuleType ruleType() {
        return RuleType.NEW_CUSTOMER_HIGH_AMOUNT;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        if (rule.getThreshold() == null || rule.getWindowMinutes() == null) {
            return false;
        }
        Instant cutoff = transaction.getTimestamp().minus(Duration.ofMinutes(rule.getWindowMinutes()));
        boolean isNewCustomer = transaction.getCustomer().getCreatedAt().isAfter(cutoff);
        boolean isHighAmount = transaction.getAmount().compareTo(rule.getThreshold()) >= 0;
        return isNewCustomer && isHighAmount;
    }
}
