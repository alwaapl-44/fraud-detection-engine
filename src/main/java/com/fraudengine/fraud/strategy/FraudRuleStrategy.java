package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;

public interface FraudRuleStrategy {

    RuleType ruleType();

    boolean evaluate(Transaction transaction, FraudRule rule);
}
