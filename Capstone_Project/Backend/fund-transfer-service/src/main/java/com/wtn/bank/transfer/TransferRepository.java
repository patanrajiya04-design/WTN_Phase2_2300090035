package com.wtn.bank.transfer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<Transfer, String> {
    Optional<Transfer> findByCustomerIdAndRequestId(Long customerId, String requestId);
    List<Transfer> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Transfer> findAllByOrderByCreatedAtDesc();
}
