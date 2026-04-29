package com.fraudengine.transaction;

import com.fraudengine.alert.AlertService;
import com.fraudengine.audit.AuditService;
import com.fraudengine.common.exception.ResourceNotFoundException;
import com.fraudengine.customer.Customer;
import com.fraudengine.customer.CustomerRepository;
import com.fraudengine.fraud.FraudEvaluationResult;
import com.fraudengine.fraud.FraudEvaluator;
import com.fraudengine.transaction.dto.TransactionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CustomerRepository customerRepository;
    private final FraudEvaluator fraudEvaluator;
    private final AlertService alertService;
    private final AuditService auditService;

    @Value("${app.fraud.alert-threshold:50}")
    private int alertThreshold;

    @Transactional(readOnly = true)
    public Page<Transaction> list(Pageable pageable) {
        return transactionRepository.findAllByOrderByTimestampDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Transaction> listByStatus(TransactionStatus status, Pageable pageable) {
        return transactionRepository.findAllByStatusOrderByTimestampDesc(status, pageable);
    }

    @Transactional(readOnly = true)
    public Transaction get(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));
    }

    @Transactional
    public Transaction ingest(TransactionRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", request.customerId()));

        Transaction transaction = new Transaction();
        transaction.setCustomer(customer);
        transaction.setAmount(request.amount());
        transaction.setCurrency(request.currency());
        transaction.setMerchant(request.merchant());
        transaction.setCountry(request.country());
        transaction.setIpAddress(request.ipAddress());
        transaction.setDeviceId(request.deviceId());
        transaction.setTimestamp(request.timestamp() != null ? request.timestamp() : Instant.now());

        FraudEvaluationResult evaluation = fraudEvaluator.evaluate(transaction);
        transaction.setRiskScore(evaluation.riskScore());
        transaction.setStatus(decideStatus(evaluation.riskScore()));

        Transaction saved = transactionRepository.save(transaction);
        fraudEvaluator.recordTriggered(saved, evaluation);

        if (evaluation.riskScore() >= alertThreshold) {
            alertService.createAlertFor(saved, evaluation);
        }

        auditService.log("TRANSACTION_INGESTED", "Transaction", saved.getId().toString(),
                "score=" + evaluation.riskScore() + ", status=" + saved.getStatus());

        return saved;
    }

    private TransactionStatus decideStatus(int riskScore) {
        if (riskScore >= 80) {
            return TransactionStatus.REJECTED;
        }
        if (riskScore >= alertThreshold) {
            return TransactionStatus.FLAGGED;
        }
        return TransactionStatus.APPROVED;
    }
}
