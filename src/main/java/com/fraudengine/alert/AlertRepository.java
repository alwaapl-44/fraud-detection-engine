package com.fraudengine.alert;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Page<Alert> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<Alert> findAllByStatusOrderByCreatedAtDesc(AlertStatus status, Pageable pageable);

    long countByStatus(AlertStatus status);

    long countBySeverity(AlertSeverity severity);

    List<Alert> findTop10ByOrderByCreatedAtDesc();

    Optional<Alert> findFirstByTransactionIdOrderByCreatedAtDesc(Long transactionId);
}
