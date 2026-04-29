package com.fraudengine.transaction;

import com.fraudengine.transaction.dto.TransactionRequest;
import com.fraudengine.transaction.dto.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Transaction ingestion and review")
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List transactions", description = "Paginated, newest first. Optional status filter.")
    public Page<TransactionResponse> list(
            @RequestParam(required = false) TransactionStatus status,
            @PageableDefault(size = 25) Pageable pageable) {
        Page<Transaction> page = (status == null)
                ? transactionService.list(pageable)
                : transactionService.listByStatus(status, pageable);
        return page.map(TransactionResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a transaction by id")
    public TransactionResponse get(@PathVariable Long id) {
        return TransactionResponse.from(transactionService.get(id));
    }

    @PostMapping
    @Operation(summary = "Ingest a transaction",
            description = "Runs the fraud rule engine, assigns a risk score, sets status, and emits an alert when the score reaches the configured threshold.")
    public ResponseEntity<TransactionResponse> ingest(@Valid @RequestBody TransactionRequest request) {
        Transaction created = transactionService.ingest(request);
        return ResponseEntity.created(URI.create("/api/transactions/" + created.getId()))
                .body(TransactionResponse.from(created));
    }
}
