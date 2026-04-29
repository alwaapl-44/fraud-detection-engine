package com.fraudengine.dashboard;

import com.fraudengine.alert.Alert;
import com.fraudengine.alert.AlertRepository;
import com.fraudengine.alert.AlertService;
import com.fraudengine.alert.AlertStatus;
import com.fraudengine.alert.dto.AlertUpdateRequest;
import com.fraudengine.fraud.RuleEvaluation;
import com.fraudengine.fraud.RuleEvaluationRepository;
import com.fraudengine.risk.RiskSummary;
import com.fraudengine.risk.RiskSummaryService;
import com.fraudengine.transaction.Transaction;
import com.fraudengine.transaction.TransactionService;
import com.fraudengine.transaction.TransactionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Server-rendered analyst dashboard. Internal only — anonymous users are bounced to the login page
 * by the dashboard {@code SecurityFilterChain}.
 */
@Controller
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final TransactionService transactionService;
    private final AlertService alertService;
    private final AlertRepository alertRepository;
    private final RuleEvaluationRepository ruleEvaluationRepository;
    private final RiskSummaryService riskSummaryService;

    @GetMapping
    public String overview(Model model) {
        RiskSummary summary = riskSummaryService.build();
        List<Transaction> recentTransactions = transactionService
                .list(PageRequest.of(0, 10))
                .getContent();
        List<Alert> recentAlerts = alertService.recent();

        model.addAttribute("active", "overview");
        model.addAttribute("summary", summary);
        model.addAttribute("recentTransactions", recentTransactions);
        model.addAttribute("recentAlerts", recentAlerts);
        return "dashboard/overview";
    }

    @GetMapping("/transactions")
    public String transactions(
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        Page<Transaction> txPage = (status == null)
                ? transactionService.list(PageRequest.of(page, 25))
                : transactionService.listByStatus(status, PageRequest.of(page, 25));
        model.addAttribute("active", "transactions");
        model.addAttribute("transactions", txPage);
        model.addAttribute("statusFilter", status);
        model.addAttribute("statuses", TransactionStatus.values());
        return "dashboard/transactions";
    }

    @GetMapping("/transactions/{id}")
    public String transactionDetail(@PathVariable Long id, Model model) {
        Transaction transaction = transactionService.get(id);
        List<RuleEvaluation> evaluations = ruleEvaluationRepository.findAllByTransactionId(id);
        Alert alert = alertRepository.findFirstByTransactionIdOrderByCreatedAtDesc(id).orElse(null);

        model.addAttribute("active", "transactions");
        model.addAttribute("transaction", transaction);
        model.addAttribute("evaluations", evaluations);
        model.addAttribute("alert", alert);
        return "dashboard/transaction-detail";
    }

    @GetMapping("/alerts")
    public String alerts(
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        Page<Alert> alertPage = (status == null)
                ? alertService.list(PageRequest.of(page, 25))
                : alertService.listByStatus(status, PageRequest.of(page, 25));
        model.addAttribute("active", "alerts");
        model.addAttribute("alerts", alertPage);
        model.addAttribute("statusFilter", status);
        model.addAttribute("statuses", AlertStatus.values());
        return "dashboard/alerts";
    }

    @GetMapping("/alerts/{id}")
    public String alertDetail(@PathVariable Long id, Model model) {
        Alert alert = alertService.get(id);
        List<RuleEvaluation> evaluations = ruleEvaluationRepository
                .findAllByTransactionId(alert.getTransaction().getId());
        model.addAttribute("active", "alerts");
        model.addAttribute("alert", alert);
        model.addAttribute("evaluations", evaluations);
        model.addAttribute("statuses", AlertStatus.values());
        return "dashboard/alert-detail";
    }

    @PostMapping("/alerts/{id}")
    public String updateAlert(
            @PathVariable Long id,
            @RequestParam AlertStatus status,
            @RequestParam(required = false) String notes) {
        alertService.update(id, new AlertUpdateRequest(status, notes));
        return "redirect:/dashboard/alerts/" + id;
    }
}
