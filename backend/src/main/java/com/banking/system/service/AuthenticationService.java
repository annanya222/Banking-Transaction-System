package com.banking.system.service;

import com.banking.system.dto.LoginRequest;
import com.banking.system.dto.LoginResponse;
import com.banking.system.dto.RegisterRequest;
import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.repository.UserRepository;
import com.banking.system.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthenticationService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email is already registered");
        }

        Customer customer = customerRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new IllegalArgumentException("Customer not found"));

        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setCustomer(customer);

        User savedUser = userRepository.save(user);

       String token = jwtService.generateToken(savedUser.getEmail());

        return new LoginResponse(
                token,
                "Bearer",
                savedUser.getUserId(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                savedUser.getCustomer().getCustomerId()
        );
    }

    public LoginResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        String token = jwtService.generateToken(user.getEmail());

        Long customerId = user.getCustomer() != null
                ? user.getCustomer().getCustomerId()
                : null;

        return new LoginResponse(
                token,
                "Bearer",
                user.getUserId(),
                user.getEmail(),
                user.getRole().name(),
                customerId
        );
    }

    public LoginResponse getCurrentUser(String email) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalArgumentException("User not found"));

    Long customerId = user.getCustomer() != null
            ? user.getCustomer().getCustomerId()
            : null;

    return new LoginResponse(
            null,
            null,
            user.getUserId(),
            user.getEmail(),
            user.getRole().name(),
            customerId
    );
}
}