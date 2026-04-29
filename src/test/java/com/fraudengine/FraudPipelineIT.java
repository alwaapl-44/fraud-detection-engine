package com.fraudengine;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Base64;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration test: spins up a real Postgres via Testcontainers,
 * exercises the REST API through Spring Security + JPA + Flyway, and
 * verifies the fraud pipeline (ingest → score → alert → summary) plus
 * security rules (anonymous + analyst access).
 *
 * Requires Docker on the host. Surefire ignores *IT.java by default;
 * run with {@code mvn verify} (Failsafe) or specifically with
 * {@code mvn -Dit.test=FraudPipelineIT failsafe:integration-test}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FraudPipelineIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private MockMvc mvc;

    private static String basic(String user, String password) {
        String token = Base64.getEncoder().encodeToString((user + ":" + password).getBytes());
        return "Basic " + token;
    }

    @Test
    @Order(1)
    void anonymous_request_to_api_returns_401() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(2)
    void analyst_cannot_create_rules() throws Exception {
        String body = """
                {"name":"created_by_analyst","ruleType":"HIGH_AMOUNT","weight":10,"threshold":1000}
                """;
        mvc.perform(post("/api/rules")
                        .header("Authorization", basic("analyst", "analyst123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(3)
    void high_risk_ingestion_creates_alert_and_updates_summary() throws Exception {
        // Diana (id=4) is seeded as BLOCKED, home country ES.
        // Rules expected to fire:
        //   BLOCKED_CUSTOMER (+60) + HIGH_AMOUNT (+40, threshold 5000)
        //   + NEW_CUSTOMER_HIGH_AMOUNT (+45, customer was just seeded; amount > 1000)
        // Total before cap: 145 → capped at 100, REJECTED, HIGH severity.
        String body = """
                {"customerId": 4, "amount": 9000.00, "currency": "EUR",
                 "merchant": "Madrid Mall", "country": "ES"}
                """;

        mvc.perform(post("/api/transactions")
                        .header("Authorization", basic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.riskScore").value(100));

        mvc.perform(get("/api/alerts")
                        .header("Authorization", basic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].severity").value("HIGH"))
                .andExpect(jsonPath("$.content[0].status").value("NEW"));

        mvc.perform(get("/api/risk/summary")
                        .header("Authorization", basic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openAlerts").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.maxRiskScore").value(100))
                .andExpect(jsonPath("$.alertsBySeverity.HIGH").value(greaterThanOrEqualTo(1)));
    }

    @Test
    @Order(4)
    void analyst_can_triage_an_open_alert() throws Exception {
        String body = """
                {"status": "IN_REVIEW", "notes": "Investigating"}
                """;
        mvc.perform(patch("/api/alerts/{id}", 1)
                        .header("Authorization", basic("analyst", "analyst123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.notes").value("Investigating"));
    }
}
