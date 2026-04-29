package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import org.springframework.stereotype.Component;

@Component
public class HighAmountStrategy implements FraudRuleStrategy {

    @Override
    public RuleType ruleType() {
        return RuleType.HIGH_AMOUNT;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        if (rule.getThreshold() == null) {
            return false;
        }
        return transaction.getAmount().compareTo(rule.getThreshold()) >= 0;
    }
}
