
package com.banking.system.repository;

import com.banking.system.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmail(String email);
    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmailAndCustomerIdNot(String email, Long customerId);

    boolean existsByPhoneAndCustomerIdNot(String phone, Long customerId);
}
