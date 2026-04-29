package com.fraudengine.transaction;

import com.fraudengine.customer.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Page<Transaction> findAllByOrderByTimestampDesc(Pageable pageable);

    Page<Transaction> findAllByStatusOrderByTimestampDesc(TransactionStatus status, Pageable pageable);

    List<Transaction> findAllByCustomerAndTimestampAfter(Customer customer, Instant after);

    long countByStatus(TransactionStatus status);

    @Query("SELECT AVG(t.riskScore) FROM Transaction t")
    Double findAverageRiskScore();

    @Query("SELECT COALESCE(MAX(t.riskScore), 0) FROM Transaction t")
    int findMaxRiskScore();
}
