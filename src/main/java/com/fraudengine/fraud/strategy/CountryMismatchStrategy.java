package com.fraudengine.fraud.strategy;

import com.fraudengine.fraud.FraudRule;
import com.fraudengine.fraud.RuleType;
import com.fraudengine.transaction.Transaction;
import org.springframework.stereotype.Component;

@Component
public class CountryMismatchStrategy implements FraudRuleStrategy {

    @Override
    public RuleType ruleType() {
        return RuleType.COUNTRY_MISMATCH;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        String customerCountry = transaction.getCustomer().getCountry();
        String txCountry = transaction.getCountry();
        return customerCountry != null && !customerCountry.equalsIgnoreCase(txCountry);
    }
}
