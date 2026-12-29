package com.wtn.bank.transaction;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TransactionRepository extends JpaRepository<TransactionEntry, Long> {
    boolean existsByReferenceAndAccountNumber(String reference, String accountNumber);
    List<TransactionEntry> findByCustomerIdOrderByTimeDescIdDesc(Long customerId);
    List<TransactionEntry> findByCustomerIdAndAccountNumberOrderByTimeDescIdDesc(Long customerId, String accountNumber);
}
