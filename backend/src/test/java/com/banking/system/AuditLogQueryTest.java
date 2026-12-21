package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.*;
import com.banking.system.security.JwtService;
import com.banking.system.service.AuditLogQueryService;
import com.banking.system.service.TransactionExecutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditLogQueryTest {
    private static final String URL = "/api/admin/audit-logs";
    @Autowired MockMvc mvc;
    @Autowired CustomerRepository customers;
    @Autowired AccountRepository accounts;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired TransactionExecutionService execution;
    @Autowired AuditLogQueryService query;

    private final String prefix = UUID.randomUUID().toString();
    private final String accountId = prefix.substring(0, 20);
    private String admin;
    private Customer customer;

    @BeforeEach
    void setup() {
        customer = new Customer();
        customer.setFullName("Audit test");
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

    private void deposit(String suffix) {
        execution.deposit(new TransactionRequest(prefix + suffix, TransactionType.DEPOSIT,
                BigDecimal.TEN, null, accountId));
    }

    @Test
    void successfulDepositAndRollback() throws Exception {
        deposit("A");
        var records = query.search(prefix, null, null, null, PageRequest.of(0, 5));
        assertEquals(1, records.getTotalElements());
        long id = records.getContent().get(0).auditId();
        mvc.perform(get(URL + "/" + id).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(prefix + "A"))
                .andExpect(jsonPath("$.action").value("SUCCESS"))
                .andExpect(jsonPath("$.details").value("DEPOSIT completed successfully"))
                .andExpect(jsonPath("$.durationMs").isNumber())
                .andExpect(jsonPath("$.threadName").isNotEmpty())
                .andExpect(jsonPath("$.transaction").doesNotExist());
        TestTransaction.flagForRollback();
        TestTransaction.end();
        assertTrue(query.find(id).isEmpty());
        assertEquals(0, query.search(prefix, null, null, null, PageRequest.of(0, 5)).getTotalElements());
    }

    @Test
    void filtersAndPagesInTransactionOrder() throws Exception {
        deposit("B");
        deposit("A");
        String today = LocalDate.now().toString();
        mvc.perform(get(URL).header("Authorization", admin).param("search", prefix.toUpperCase())
                .param("transactionType", "DEPOSIT").param("fromDate", today).param("toDate", today)
                .param("page", "1").param("size", "1").param("sortBy", "transactionId").param("direction", "asc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].transactionId").value(prefix + "B"));
        mvc.perform(get(URL).header("Authorization", admin).param("search", prefix).param("transactionType", "TRANSFER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(URL).header("Authorization", admin).param("search", prefix)
                .param("toDate", LocalDate.now().minusDays(1).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void browseReturnsNewestIdsFirstWithoutTotals() throws Exception {
        deposit("A");
        deposit("B");
        for (int page = 0; page < 2; page++) {
            mvc.perform(get(URL + "/browse").header("Authorization", admin)
                    .param("search", prefix).param("transactionType", "DEPOSIT")
                    .param("page", String.valueOf(page)).param("size", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].transactionId").value(prefix + (page == 0 ? "B" : "A")))
                    .andExpect(jsonPath("$.hasNext").value(page == 0))
                    .andExpect(jsonPath("$.totalElements").doesNotExist());
        }
    }

    @Test
    void statisticsIncludeNewDeposits() throws Exception {
        var before = query.statistics();
        deposit("A");
        mvc.perform(get(URL + "/stats").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecords").value(before.totalRecords() + 1))
                .andExpect(jsonPath("$.todayRecords").value(before.todayRecords() + 1));
    }

    @Test
    void rejectsInvalidFiltersAndMissingRecord() throws Exception {
        for (String params : new String[]{"size=101", "page=-1", "sortBy=password", "direction=bad",
                "transactionType=BAD", "fromDate=2026-02-01&toDate=2026-01-01"}) {
            mvc.perform(get(URL + "?" + params).header("Authorization", admin)).andExpect(status().isBadRequest());
        }
        mvc.perform(get(URL + "/-1").header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    void allEndpointsRequireAdmin() throws Exception {
        String customerToken = token(Role.CUSTOMER);
        for (String path : new String[]{URL, URL + "/browse", URL + "/stats", URL + "/1"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", customerToken)).andExpect(status().isForbidden());
        }
    }
}
