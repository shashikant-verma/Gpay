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

        // Public handle lookup (must not expose balance or sensitive fields)
        mockMvc.perform(get("/api/v1/user/bob_jones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.handle").value("bob_jones@flowpay"))
                .andExpect(jsonPath("$.data.name").value("Bob Jones"))
                .andExpect(jsonPath("$.data.balance").doesNotExist())
                .andExpect(jsonPath("$.data.phone_number").doesNotExist())
                .andExpect(jsonPath("$.data.pin_hash").doesNotExist());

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

    @Test
    void transfer_sameIdempotencyKeyAcrossUsers_isolatedPerAuthenticatedSender() throws Exception {
        MvcResult aliceRes = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Alice One", "phone_number": "+919833333331", "pin": "1234"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String aliceToken = objectMapper.readTree(aliceRes.getResponse().getContentAsString())
                .at("/data/jwt_token").asText();

        MvcResult bobRes = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Bob Two", "phone_number": "+919833333332", "pin": "5678"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String bobToken = objectMapper.readTree(bobRes.getResponse().getContentAsString())
                .at("/data/jwt_token").asText();

        String sharedKey = "ABC123";

        MvcResult txA = mockMvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", sharedKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recipient_handle": "bob_two", "amount": 100.00, "pin": "1234", "description": "A->B"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sender.handle").value("alice_one@flowpay"))
                .andReturn();
        String txAId = objectMapper.readTree(txA.getResponse().getContentAsString())
                .at("/data/transaction_id").asText();

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + bobToken)
                        .header("Idempotency-Key", sharedKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recipient_handle": "alice_one", "amount": 250.00, "pin": "5678", "description": "B->A"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sender.handle").value("bob_two@flowpay"))
                .andExpect(jsonPath("$.data.amount").value("250.00"));

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", sharedKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recipient_handle": "bob_two", "amount": 100.00, "pin": "1234", "description": "A->B"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.transaction_id").value(txAId));

        // Non-participant cannot access another user's transaction detail
        MvcResult charlieRes = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Charlie Three", "phone_number": "+919833333333", "pin": "9999"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String charlieToken = objectMapper.readTree(charlieRes.getResponse().getContentAsString())
                .at("/data/jwt_token").asText();

        mockMvc.perform(get("/api/v1/transactions/" + txAId)
                        .header("Authorization", "Bearer " + charlieToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    @Test
    void actuatorHealth_isPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
