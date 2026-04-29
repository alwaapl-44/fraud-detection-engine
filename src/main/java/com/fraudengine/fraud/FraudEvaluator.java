package com.fraudengine.fraud;

import com.fraudengine.fraud.strategy.FraudRuleStrategy;
import com.fraudengine.transaction.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class FraudEvaluator {

    private static final Logger log = LoggerFactory.getLogger(FraudEvaluator.class);
    private static final int MAX_SCORE = 100;

    private final FraudRuleRepository ruleRepository;
    private final RuleEvaluationRepository evaluationRepository;
    private final Map<RuleType, FraudRuleStrategy> strategies;

    public FraudEvaluator(FraudRuleRepository ruleRepository,
                          RuleEvaluationRepository evaluationRepository,
                          List<FraudRuleStrategy> strategyList) {
        this.ruleRepository = ruleRepository;
        this.evaluationRepository = evaluationRepository;
        this.strategies = new EnumMap<>(RuleType.class);
        for (FraudRuleStrategy s : strategyList) {
            this.strategies.put(s.ruleType(), s);
        }
    }

    public FraudEvaluationResult evaluate(Transaction transaction) {
        List<FraudRule> enabledRules = ruleRepository.findAllByEnabledTrue();
        List<FraudRule> triggered = new ArrayList<>();
        int score = 0;

        for (FraudRule rule : enabledRules) {
            FraudRuleStrategy strategy = strategies.get(rule.getRuleType());
            if (strategy == null) {
                log.warn("No strategy registered for rule type {}", rule.getRuleType());
                continue;
            }
            if (strategy.evaluate(transaction, rule)) {
                triggered.add(rule);
                score += rule.getWeight();
            }
        }

        return new FraudEvaluationResult(Math.min(score, MAX_SCORE), triggered);
    }

    @Transactional
    public void recordTriggered(Transaction savedTransaction, FraudEvaluationResult result) {
        for (FraudRule rule : result.triggeredRules()) {
            RuleEvaluation evaluation = new RuleEvaluation();
            evaluation.setTransaction(savedTransaction);
            evaluation.setRule(rule);
            evaluation.setTriggered(true);
            evaluationRepository.save(evaluation);
        }
    }
}
