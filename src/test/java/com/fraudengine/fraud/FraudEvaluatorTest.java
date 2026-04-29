package com.fraudengine.fraud;

import com.fraudengine.fraud.strategy.FraudRuleStrategy;
import com.fraudengine.transaction.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FraudEvaluatorTest {

    @Mock private FraudRuleRepository ruleRepository;
    @Mock private RuleEvaluationRepository evaluationRepository;

    /** Trivial strategy that triggers based on a constant. */
    private static FraudRuleStrategy strategy(RuleType type, boolean alwaysTrigger) {
        return new FraudRuleStrategy() {
            @Override public RuleType ruleType() { return type; }
            @Override public boolean evaluate(Transaction t, FraudRule r) { return alwaysTrigger; }
        };
    }

    private FraudEvaluator newEvaluator(FraudRuleStrategy... strategies) {
        return new FraudEvaluator(ruleRepository, evaluationRepository, List.of(strategies));
    }

    @Test
    void returns_zero_score_when_no_rules_enabled() {
        when(ruleRepository.findAllByEnabledTrue()).thenReturn(List.of());
        FraudEvaluator evaluator = newEvaluator(strategy(RuleType.HIGH_AMOUNT, true));

        Transaction tx = TestData.transaction(TestData.activeCustomer(), BigDecimal.TEN, "US");
        FraudEvaluationResult result = evaluator.evaluate(tx);

        assertThat(result.riskScore()).isZero();
        assertThat(result.triggeredRules()).isEmpty();
    }

    @Test
    void sums_weights_of_triggered_rules() {
        FraudRule r1 = TestData.rule(RuleType.HIGH_AMOUNT, 40);
        FraudRule r2 = TestData.rule(RuleType.COUNTRY_MISMATCH, 25);
        when(ruleRepository.findAllByEnabledTrue()).thenReturn(List.of(r1, r2));

        FraudEvaluator evaluator = newEvaluator(
                strategy(RuleType.HIGH_AMOUNT, true),
                strategy(RuleType.COUNTRY_MISMATCH, true));

        Transaction tx = TestData.transaction(TestData.activeCustomer(), BigDecimal.TEN, "US");
        FraudEvaluationResult result = evaluator.evaluate(tx);

        assertThat(result.riskScore()).isEqualTo(65);
        assertThat(result.triggeredRules()).containsExactly(r1, r2);
    }

    @Test
    void caps_score_at_100() {
        FraudRule r1 = TestData.rule(RuleType.HIGH_AMOUNT, 60);
        FraudRule r2 = TestData.rule(RuleType.BLOCKED_CUSTOMER, 60);
        when(ruleRepository.findAllByEnabledTrue()).thenReturn(List.of(r1, r2));

        FraudEvaluator evaluator = newEvaluator(
                strategy(RuleType.HIGH_AMOUNT, true),
                strategy(RuleType.BLOCKED_CUSTOMER, true));

        Transaction tx = TestData.transaction(TestData.activeCustomer(), BigDecimal.TEN, "US");
        FraudEvaluationResult result = evaluator.evaluate(tx);

        assertThat(result.riskScore()).isEqualTo(100);
    }

    @Test
    void ignores_rules_without_a_matching_strategy() {
        FraudRule orphan = TestData.rule(RuleType.VELOCITY, 35);
        when(ruleRepository.findAllByEnabledTrue()).thenReturn(List.of(orphan));

        FraudEvaluator evaluator = newEvaluator(strategy(RuleType.HIGH_AMOUNT, true));

        Transaction tx = TestData.transaction(TestData.activeCustomer(), BigDecimal.TEN, "US");
        FraudEvaluationResult result = evaluator.evaluate(tx);

        assertThat(result.riskScore()).isZero();
        assertThat(result.triggeredRules()).isEmpty();
    }

    @Test
    void records_evaluations_only_for_triggered_rules() {
        FraudRule r1 = TestData.rule(RuleType.HIGH_AMOUNT, 40);
        FraudRule r2 = TestData.rule(RuleType.COUNTRY_MISMATCH, 25);
        FraudEvaluator evaluator = newEvaluator();

        Transaction saved = TestData.transaction(TestData.activeCustomer(), BigDecimal.TEN, "US");
        saved.setId(99L);
        FraudEvaluationResult result = new FraudEvaluationResult(65, List.of(r1, r2));

        evaluator.recordTriggered(saved, result);

        ArgumentCaptor<RuleEvaluation> captor = ArgumentCaptor.forClass(RuleEvaluation.class);
        verify(evaluationRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(RuleEvaluation::getRule, RuleEvaluation::isTriggered, RuleEvaluation::getTransaction)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(r1, true, saved),
                        org.assertj.core.groups.Tuple.tuple(r2, true, saved));
    }

    @Test
    void records_nothing_when_no_rules_triggered() {
        FraudEvaluator evaluator = newEvaluator();
        Transaction saved = TestData.transaction(TestData.activeCustomer(), BigDecimal.TEN, "US");

        evaluator.recordTriggered(saved, new FraudEvaluationResult(0, List.of()));

        verifyNoInteractions(evaluationRepository);
    }
}
