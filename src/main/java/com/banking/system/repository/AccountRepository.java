package com.banking.system.repository;

import com.banking.system.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, String> {

List<Account> findAllByCustomer_CustomerId(Long customerId);

}
