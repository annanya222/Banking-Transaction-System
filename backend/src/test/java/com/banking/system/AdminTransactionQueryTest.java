package com.banking.system;

import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import com.banking.system.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminTransactionQueryTest {
    private static final String URL = "/api/admin/transactions";
    @Autowired MockMvc mvc;
    @Autowired CustomerRepository customers;
    @Autowired AccountRepository accounts;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbc;

    private final String prefix = UUID.randomUUID().toString();
    private final String accountId = prefix.substring(0, 20);
    private String admin;
    private Customer customer;

    @BeforeEach
    void setup() {
        customer = new Customer();
        customer.setFullName("Admin transaction test");
        customer.setEmail(prefix + "@example.test");
        customer.setPhone("9" + prefix.substring(0, 8) + "1");
        customer.setIsActive(true);
        customers.saveAndFlush(customer);
        Account account = new Account();
        account.setAccountId(accountId);
        account.setCustomer(customer);
        accounts.saveAndFlush(account);
        admin = token(Role.ADMIN);
    }

    private String token(Role role) {
        User user = new User();
        user.setRole(role);
        user.setEmail(role + prefix + "@example.test");
        user.setPasswordHash("unused");
        if (role == Role.CUSTOMER) user.setCustomer(customer);
        users.saveAndFlush(user);
        return "Bearer " + jwt.generateToken(user.getEmail());
    }

    private void insert(int number, boolean debit) {
        jdbc.update("""
                insert into bank_transactions (transaction_id, transaction_type, requested_amount,
                    amount, status, source_account_id, destination_account_id, created_at)
                values (?, ?, 10, 10, 'SUCCESS', ?, ?, '2026-01-01 00:00:00')
                """, prefix + number, debit ? "WITHDRAWAL" : "DEPOSIT",
                debit ? accountId : null, debit ? null : accountId);
    }

    @Test
    void defaultsTo25AndBreaksTimestampTiesById() throws Exception {
        for (int i = 10; i < 36; i++) insert(i, false);
        mvc.perform(get(URL).header("Authorization", admin).param("accountId", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(25))
                .andExpect(jsonPath("$.content[0].transactionId").value(prefix + 35))
                .andExpect(jsonPath("$.content[24].transactionId").value(prefix + 11))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.totalElements").doesNotExist());
        mvc.perform(get(URL).header("Authorization", admin).param("accountId", accountId).param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].transactionId").value(prefix + 10))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void filtersBothAccountDirectionsAndCountsOnlyMatches() throws Exception {
        insert(1, false);
        insert(2, true);
        mvc.perform(get(URL).header("Authorization", admin).param("accountId", accountId)
                        .param("sortBy", "transactionId").param("direction", "asc").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.content[0].destinationAccount").value(accountId))
                .andExpect(jsonPath("$.content[0].requestedAmount").doesNotExist());
        mvc.perform(get(URL).header("Authorization", admin).param("accountId", accountId)
                        .param("type", "WITHDRAWAL").param("status", "SUCCESS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].sourceAccount").value(accountId));
        mvc.perform(get(URL + "/count").header("Authorization", admin)
                        .param("accountId", accountId).param("type", "DEPOSIT"))
                .andExpect(status().isOk()).andExpect(content().string("1"));
    }

    @Test
    void searchesByExactIdAndRespectsStatus() throws Exception {
        insert(1, false);
        mvc.perform(get(URL).header("Authorization", admin).param("transactionId", prefix + 1))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].transactionId").value(prefix + 1));
        mvc.perform(get(URL).header("Authorization", admin).param("transactionId", prefix + 1)
                        .param("status", "FAILED"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void includesEachAttemptEvenWhenIdsRepeat() throws Exception {
        insert(1, false);
        for (String outcome : new String[]{"FAILED", "REJECTED", "REJECTED"}) {
            jdbc.update("""
                    insert into failed_transactions (transaction_id, source_account_id, error_category,
                        failure_reason, outcome, failed_at)
                    values (?, ?, 'Test', 'private details', ?, '2026-01-02 00:00:00')
                    """, prefix + 1, accountId, outcome);
        }
        mvc.perform(get(URL).header("Authorization", admin).param("transactionId", prefix + 1)
                        .param("size", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.content[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.content[1].status").value("REJECTED"));
        mvc.perform(get(URL).header("Authorization", admin).param("transactionId", prefix + 1)
                        .param("size", "2").param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.content[0].status").value("FAILED"))
                .andExpect(jsonPath("$.content[1].status").value("SUCCESS"));
        for (String outcome : new String[]{"FAILED", "REJECTED"}) {
            mvc.perform(get(URL).header("Authorization", admin).param("accountId", accountId)
                            .param("status", outcome))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].status").value(outcome))
                    .andExpect(jsonPath("$.content[0].failureId").isNumber())
                    .andExpect(jsonPath("$.content[0].sourceAccount").value(accountId))
                    .andExpect(jsonPath("$.content[0].amount").doesNotExist())
                    .andExpect(jsonPath("$.content[0].type").doesNotExist())
                    .andExpect(jsonPath("$.content[0].failureReason").doesNotExist());
        }
        mvc.perform(get(URL + "/count").header("Authorization", admin).param("accountId", accountId))
                .andExpect(status().isOk()).andExpect(content().string("4"));
        mvc.perform(get(URL + "/count").header("Authorization", admin).param("accountId", accountId)
                        .param("status", "REJECTED"))
                .andExpect(status().isOk()).andExpect(content().string("2"));
    }

    @Test
    void rejectsInvalidPagesAndSorts() throws Exception {
        for (String param : new String[]{"size=0", "size=101", "page=-1", "direction=no", "sortBy=customer",
                "type=INVALID", "page=2147483647"}) {
            mvc.perform(get(URL + "?" + param).header("Authorization", admin))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void bothEndpointsRequireAdmin() throws Exception {
        String regular = token(Role.CUSTOMER);
        for (String path : new String[]{URL, URL + "/count"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", regular)).andExpect(status().isForbidden());
        }
    }
}
