package uz.atto.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import uz.atto.card.TransportCardRepository;
import uz.atto.terminal.TerminalMode;
import uz.atto.terminal.TerminalRepository;
import uz.atto.terminal.TerminalStatus;
import uz.atto.terminal.TransportType;
import uz.atto.transaction.TransactionRepository;
import uz.atto.user.UserRepository;
import uz.atto.wallet.WalletRepository;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class PassengerMvpIntegrationTest {
    private static final String PHONE = "+998901112233";
    private static final String PASSWORD = "PassengerPass123!";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransportCardRepository cardRepository;

    @Autowired
    private TerminalRepository terminalRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void clearPassengerData() {
        transactionRepository.deleteAll();
        cardRepository.deleteAll();
        walletRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void passengerCanRegisterTopUpPayReplayAndBlockOwnedCard() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody()))
                .andExpect(status().isCreated());

        var login = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + PHONE + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        UUID userId = userRepository.findByPhoneNormalized(PHONE).orElseThrow().getId();

        mockMvc.perform(post("/api/v1/cards")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardNumber\":\"123456789012\",\"type\":\"MAIN\"}"))
                .andExpect(status().isCreated());
        UUID cardId = cardRepository.findByUserIdOrderByCreatedAtDesc(userId).getFirst().getId();

        mockMvc.perform(post("/api/v1/wallet/top-ups")
                        .session(session)
                        .with(csrf())
                        .header("Idempotency-Key", "integration-top-up-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"10000\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value("10000.00"))
                .andExpect(jsonPath("$.mode").value("TEST"));

        var testTerminal = terminalRepository.findByStatusOrderByName(TerminalStatus.ACTIVE).stream()
                .filter(terminal -> terminal.getTransportType() == TransportType.BUS)
                .filter(terminal -> terminal.getMode() == TerminalMode.TEST)
                .findFirst()
                .orElseThrow();
        String paymentBody = "{\"cardId\":\"" + cardId + "\",\"terminalId\":\"" + testTerminal.getId() + "\"}";
        mockMvc.perform(post("/api/v1/payments")
                        .session(session)
                        .with(csrf())
                        .header("Idempotency-Key", "integration-payment-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transaction.amount").value("2500.00"))
                .andExpect(jsonPath("$.wallet.balance").value("7500.00"))
                .andExpect(jsonPath("$.transaction.mode").value("TEST"));

        UUID originalTransactionId = transactionRepository.findByUserIdAndIdempotencyKey(userId, "integration-payment-1")
                .orElseThrow()
                .getId();
        mockMvc.perform(post("/api/v1/payments")
                        .session(session)
                        .with(csrf())
                        .header("Idempotency-Key", "integration-payment-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transaction.id").value(originalTransactionId.toString()))
                .andExpect(jsonPath("$.wallet.balance").value("7500.00"));

        jdbcTemplate.execute("ALTER TABLE atto.transactions ADD CONSTRAINT ck_test_force_payment_rollback " +
                "CHECK (idempotency_key <> 'integration-rollback')");
        try {
            mockMvc.perform(post("/api/v1/payments")
                            .session(session)
                            .with(csrf())
                            .header("Idempotency-Key", "integration-rollback")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(paymentBody))
                    .andExpect(status().isConflict());
        } finally {
            jdbcTemplate.execute("ALTER TABLE atto.transactions DROP CONSTRAINT ck_test_force_payment_rollback");
        }
        assertThat(walletRepository.findByUserId(userId).orElseThrow().getBalance()).isEqualByComparingTo("7500.00");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> firstPayment = concurrentPayment(executor, ready, start, session, "integration-parallel-1", paymentBody);
            Future<Integer> secondPayment = concurrentPayment(executor, ready, start, session, "integration-parallel-2", paymentBody);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(firstPayment.get(20, TimeUnit.SECONDS)).isEqualTo(201);
            assertThat(secondPayment.get(20, TimeUnit.SECONDS)).isEqualTo(201);
        } finally {
            executor.shutdownNow();
        }

        mockMvc.perform(patch("/api/v1/cards/" + cardId + "/block")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk());
        long transactionsBeforeRejectedPayment = transactionRepository.count();
        mockMvc.perform(post("/api/v1/payments")
                        .session(session)
                        .with(csrf())
                        .header("Idempotency-Key", "integration-payment-blocked")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody))
                .andExpect(status().isUnprocessableEntity());

        assertThat(walletRepository.findByUserId(userId).orElseThrow().getBalance()).isEqualByComparingTo("2500.00");
        assertThat(transactionRepository.count()).isEqualTo(transactionsBeforeRejectedPayment);
    }

    private Future<Integer> concurrentPayment(
            ExecutorService executor,
            CountDownLatch ready,
            CountDownLatch start,
            MockHttpSession session,
            String idempotencyKey,
            String body
    ) {
        return executor.submit(() -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/v1/payments")
                            .session(session)
                            .with(csrf())
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        });
    }

    private String registerBody() {
        return "{\"firstName\":\"Ali\",\"lastName\":\"Valiyev\",\"phone\":\"" + PHONE
                + "\",\"password\":\"" + PASSWORD + "\",\"passwordConfirmation\":\"" + PASSWORD + "\"}";
    }
}