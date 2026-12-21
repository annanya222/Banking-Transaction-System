package com.banking.system;

import com.banking.system.entity.Customer;
import com.banking.system.entity.FailedTransaction;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.repository.FailedTransactionRepository;
import com.banking.system.repository.UserRepository;
import com.banking.system.security.JwtService;
import com.banking.system.service.FailedTransactionQueryService;
import com.banking.system.service.FailureRecordingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FailedTransactionQueryTest {

    @Autowired private FailedTransactionQueryService queryService;
    @Autowired private FailedTransactionRepository failureRepository;
    @Autowired private FailureRecordingService failureRecordingService;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private final List<FailedTransaction> createdRecords = new ArrayList<>();
    private Customer customer;
    private User admin;
    private User regularUser;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        customer = new Customer();
        customer.setFullName("Failure query test customer");
        customer.setEmail("failure-query-" + suffix + "@example.test");
        customer.setPhone("9" + suffix.replace("-", "").substring(0, 9));
        customer.setIsActive(true);
        customer = customerRepository.saveAndFlush(customer);

        admin = createUser("failure-admin-" + suffix + "@example.test", Role.ADMIN, null);
        regularUser = createUser("failure-customer-" + suffix + "@example.test", Role.CUSTOMER, customer);
    }

    @AfterEach
    void tearDown() {
        failureRepository.deleteAll(createdRecords);
        userRepository.deleteAll(List.of(admin, regularUser));
        customerRepository.delete(customer);
    }

    @Test
    void searchFiltersSortsAndPaginatesFailureRecords() {
        String prefix = "READ-" + UUID.randomUUID().toString().substring(0, 8) + "-";
        save(prefix + "A", "FAILED", "InsufficientBalanceException", "SRC-101", "DEST-201");
        save(prefix + "B", "FAILED", "InsufficientBalanceException", "SRC-102", null);
        save(prefix + "C", "REJECTED", "InvalidTransactionException", null, "DEST-203");

        var result = queryService.search("", prefix, "SRC-10", "InsufficientBalance", "FAILED",
                LocalDate.now(), LocalDate.now(), PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "transactionId")));

        assertEquals(2, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertTrue(result.getContent().get(0).transactionId().endsWith("B"));
        assertEquals("SRC-102", result.getContent().get(0).sourceAccountId());
    }

    @Test
    void statisticsIncludeTotalAndTodaysFailedAndRejectedCounts() {
        long totalRecords = failureRepository.count();
        long todayRecords = failureRepository.countByFailedAtGreaterThanEqual(LocalDate.now().atStartOfDay());
        long totalFailures = failureRepository.countByOutcome("FAILED");
        long todayFailures = failureRepository.countByOutcomeAndFailedAtGreaterThanEqual("FAILED", LocalDate.now().atStartOfDay());
        long totalRejected = failureRepository.countByOutcome("REJECTED");
        long todayRejected = failureRepository.countByOutcomeAndFailedAtGreaterThanEqual("REJECTED", LocalDate.now().atStartOfDay());

        save("STATS-" + UUID.randomUUID(), "FAILED", "Failure", null, null);
        save("STATS-" + UUID.randomUUID(), "REJECTED", "Rejected", null, null);

        var stats = queryService.statistics();
        assertEquals(totalRecords + 2, stats.totalRecords());
        assertEquals(todayRecords + 2, stats.todayRecords());
        assertEquals(totalFailures + 1, stats.totalFailures());
        assertEquals(todayFailures + 1, stats.todayFailures());
        assertEquals(totalRejected + 1, stats.totalRejected());
        assertEquals(todayRejected + 1, stats.todayRejected());
    }

    @Test
    void adminCanRetrieveFailureRecordsAndStatistics() throws Exception {
        String token = jwtService.generateToken(admin.getEmail());
        mockMvc.perform(get("/api/admin/failed-transactions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/failed-transactions/stats")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotRetrieveFailureRecordsOrStatistics() throws Exception {
        String token = jwtService.generateToken(regularUser.getEmail());
        mockMvc.perform(get("/api/admin/failed-transactions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/failed-transactions/stats")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserCannotRetrieveFailureRecords() throws Exception {
        mockMvc.perform(get("/api/admin/failed-transactions"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/failed-transactions/stats"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void failureRecordingCommitsWhenCallingTransactionRollsBack() {
        String transactionId = "ROLLBACK-" + UUID.randomUUID();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> {
            failureRecordingService.recordFailure(transactionId, "SRC-ROLLBACK", null,
                    "InvalidTransactionException", "Rejected during transaction", "REJECTED");
            status.setRollbackOnly();
        });

        List<FailedTransaction> records = failureRepository.findByTransactionId(transactionId);
        assertEquals(1, records.size());
        createdRecords.addAll(records);
    }

    private User createUser(String email, Role role, Customer linkedCustomer) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("FailureTestPassword123"));
        user.setRole(role);
        user.setCustomer(linkedCustomer);
        return userRepository.saveAndFlush(user);
    }

    private void save(String transactionId, String outcome, String category, String source, String destination) {
        FailedTransaction failure = new FailedTransaction();
        failure.setTransactionId(transactionId);
        failure.setOutcome(outcome);
        failure.setErrorCategory(category);
        failure.setFailureReason("Test failure message");
        failure.setSourceAccountId(source);
        failure.setDestinationAccountId(destination);
        createdRecords.add(failureRepository.saveAndFlush(failure));
    }
}
