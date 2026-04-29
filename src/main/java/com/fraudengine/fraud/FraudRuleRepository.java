package com.fraudengine.fraud;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FraudRuleRepository extends JpaRepository<FraudRule, Long> {
    List<FraudRule> findAllByEnabledTrue();

    Optional<FraudRule> findByName(String name);

    boolean existsByName(String name);
}
