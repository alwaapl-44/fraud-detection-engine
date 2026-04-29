package com.fraudengine.fraud.strategy;

import com.fraudengine.customer.CustomerStatus;
import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import org.springframework.stereotype.Component;

@Component
public class BlockedCustomerStrategy implements FraudRuleStrategy {

    @Override
    public RuleType ruleType() {
        return RuleType.BLOCKED_CUSTOMER;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        return transaction.getCustomer().getStatus() == CustomerStatus.BLOCKED;
    }
}
