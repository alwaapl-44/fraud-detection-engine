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
 * Triggers when the transaction's country is one the customer has never transacted from
 * before within the lookback window (or lifetime if no window is set). Distinct from
 * {@link CountryMismatchStrategy}, which compares against the customer's registered home
 * country.
 *
 * Skipped on the first transaction (no history) so it doesn't fire on every newcomer.
 */
@Component
@RequiredArgsConstructor
public class NewCountryForCustomerStrategy implements FraudRuleStrategy {

    private final TransactionRepository transactionRepository;

    @Override
    public RuleType ruleType() {
        return RuleType.NEW_COUNTRY_FOR_CUSTOMER;
    }

    @Override
    public boolean evaluate(Transaction transaction, FraudRule rule) {
        String currentCountry = transaction.getCountry();
        if (currentCountry == null || currentCountry.isBlank()) {
            return false;
        }

        Instant lookback = (rule.getWindowMinutes() != null)
                ? transaction.getTimestamp().minus(Duration.ofMinutes(rule.getWindowMinutes()))
                : Instant.EPOCH;

        List<Transaction> history = transactionRepository
                .findAllByCustomerAndTimestampAfter(transaction.getCustomer(), lookback);

        if (history.isEmpty()) {
            return false;
        }

        Set<String> seenCountries = history.stream()
                .map(Transaction::getCountry)
                .filter(c -> c != null && !c.isBlank())
                .map(String::toUpperCase)
                .collect(Collectors.toSet());

        return !seenCountries.contains(currentCountry.toUpperCase());
    }
}
