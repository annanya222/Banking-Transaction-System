
package com.banking.system;

import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.repository.UserRepository;
import com.banking.system.security.JwtService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Customer customer1;
    private Customer customer2;

    private User user1;
    private User user2;
    private User admin;

    @BeforeEach
    void setUp() {

        customer1 = createCustomer(
                "Security Test Customer 1",
                "security1@test.com",
                "9876500001"
        );

        customer2 = createCustomer(
                "Security Test Customer 2",
                "security2@test.com",
                "9876500002"
        );

        user1 = createUser("security1@test.com", customer1);
        user2 = createUser("security2@test.com", customer2);
        admin = createAdmin("security-admin@test.com");
    }

    @AfterEach
    void tearDown() {

        userRepository.deleteAll(java.util.List.of(user1, user2, admin));

        customerRepository.deleteAll(
                java.util.List.of(customer1, customer2)
        );
    }

    private Customer createCustomer(
            String name,
            String email,
            String phone) {

        Customer customer = new Customer();
        customer.setFullName(name);
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setIsActive(true);

        return customerRepository.saveAndFlush(customer);
    }

    private User createUser(String email, Customer customer) {

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode("TestPassword123")
        );
        user.setRole(Role.CUSTOMER);
        user.setCustomer(customer);

        return userRepository.saveAndFlush(user);
    }

    private User createAdmin(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("TestPassword123"));
        user.setRole(Role.ADMIN);
        return userRepository.saveAndFlush(user);
    }

    @Test
    void missingJwtShouldReturnUnauthorized() throws Exception {

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidJwtShouldReturnUnauthorized() throws Exception {

        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validJwtWithNonExistingUserShouldFailAuthentication() throws Exception {

        String token = jwtService.generateToken(
                "nonexisting-security-user@test.com"
        );

        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerShouldAccessOwnDashboard() throws Exception {

        String token = jwtService.generateToken(user1.getEmail());

        mockMvc.perform(get(
                "/api/dashboard/summary/" + customer1.getCustomerId()
        )
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void customerShouldNotAccessAnotherCustomersDashboard() throws Exception {

        String token = jwtService.generateToken(user1.getEmail());

        mockMvc.perform(get(
                "/api/dashboard/summary/" + customer2.getCustomerId()
        )
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanRetrieveDeactivatedCustomers() throws Exception {
        String token = jwtService.generateToken(admin.getEmail());
        mockMvc.perform(get("/api/customers/deactivated")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotRetrieveDeactivatedCustomers() throws Exception {
        String token = jwtService.generateToken(user1.getEmail());
        mockMvc.perform(get("/api/customers/deactivated")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotReactivateCustomer() throws Exception {
        String token = jwtService.generateToken(user1.getEmail());
        mockMvc.perform(patch("/api/customers/{id}/reactivate", customer2.getCustomerId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
