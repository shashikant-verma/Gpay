package com.flowpay.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowpay.repository.DemoTransactionRepository;
import com.flowpay.repository.IdempotencyKeyRepository;
import com.flowpay.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DemoTransactionRepository transactionRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @BeforeEach
    void cleanDatabase() {
        idempotencyKeyRepository.deleteAll();
        transactionRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void fullPaymentFlow_signupSigninLookupTransferAndHistory() throws Exception {
        String aliceSignupJson = """
                {
                  "name": "Alice Smith",
                  "phone_number": "+919811111111",
                  "pin": "1234"
                }
                """;
        MvcResult aliceResult = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aliceSignupJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.handle").value("alice_smith@flowpay"))
                .andExpect(jsonPath("$.data.balance").value("10000.00"))
                .andReturn();

        JsonNode aliceNode = objectMapper.readTree(aliceResult.getResponse().getContentAsString());
        String aliceToken = aliceNode.at("/data/jwt_token").asText();
        assertThat(aliceToken).isNotBlank();

        String bobSignupJson = """
                {
                  "name": "Bob Jones",
                  "phone_number": "+919822222222",
                  "pin": "4321"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bobSignupJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.handle").value("bob_jones@flowpay"));

        // Public handle lookup
        mockMvc.perform(get("/api/v1/user/bob_jones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.handle").value("bob_jones@flowpay"));

        // Protected balance endpoint requires JWT
        mockMvc.perform(get("/api/v1/user/balance"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        // Protected balance endpoint succeeds with JWT
        mockMvc.perform(get("/api/v1/user/balance")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value("10000.00"));

        // Transfer with Idempotency-Key
        String idempotencyKey = UUID.randomUUID().toString();
        String transferJson = """
                {
                  "recipient_handle": "bob_jones",
                  "amount": 500.00,
                  "pin": "1234",
                  "description": "Dinner split"
                }
                """;

        MvcResult transferResult = mockMvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sender.balance_after").value("9500.00"))
                .andExpect(jsonPath("$.data.recipient.balance_after").value("10500.00"))
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andReturn();

        String referenceId = objectMapper.readTree(transferResult.getResponse().getContentAsString())
                .at("/data/transaction_id").asText();

        // Retry with same Idempotency-Key returns 200 cached response
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.transaction_id").value(referenceId));

        // Transaction history
        mockMvc.perform(get("/api/v1/transactions?limit=10&offset=0&status=SUCCESS")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.transactions[0].transaction_id").value(referenceId))
                .andExpect(jsonPath("$.data.transactions[0].type").value("SENT"))
                .andExpect(jsonPath("$.data.pagination.total").value(1));

        // Transaction detail by referenceId
        mockMvc.perform(get("/api/v1/transactions/" + referenceId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reference_id").value(referenceId))
                .andExpect(jsonPath("$.data.sender_balance_before").value("10000.00"))
                .andExpect(jsonPath("$.data.sender_balance_after").value("9500.00"));
    }
}
