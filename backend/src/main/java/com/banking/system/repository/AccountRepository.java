package com.banking.system.repository;

import com.banking.system.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {

List<Account> findAllByCustomer_CustomerId(Long customerId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT a FROM Account a WHERE a.customer.customerId = :customerId")
  List<Account> findAllByCustomerIdForUpdate(@Param("customerId") Long customerId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT a FROM Account a WHERE a.accountId = :accountId")
  Optional<Account> findByAccountIdForUpdate(@Param("accountId") String accountId);


  @Query("""
        SELECT COUNT(a)
        FROM Account a
        WHERE a.customer.customerId = :customerId
        """)
Long countCustomerAccounts(@Param("customerId") Long customerId);


@Query("""
        SELECT COALESCE(SUM(a.balance), 0)
        FROM Account a
        WHERE a.customer.customerId = :customerId
        """)
BigDecimal getTotalBalanceByCustomerId(@Param("customerId") Long customerId);

}
