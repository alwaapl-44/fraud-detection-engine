package com.fraudengine.fraud;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RuleEvaluationRepository extends JpaRepository<RuleEvaluation, Long> {

    List<RuleEvaluation> findAllByTransactionId(Long transactionId);

    /**
     * Returns the top triggered rules ordered by trigger count desc.
     * Each row is [ruleName, ruleType, count].
     */
    @Query("""
            SELECT r.name, r.ruleType, COUNT(re)
              FROM RuleEvaluation re JOIN re.rule r
             WHERE re.triggered = true
          GROUP BY r.name, r.ruleType
          ORDER BY COUNT(re) DESC
            """)
    List<Object[]> findTopTriggeredRules(Pageable pageable);
}
