package com.wtn.bank.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventKeyAndCustomerIdAndMessage(String eventKey, Long customerId, String message);
    List<Notification> findTop50ByCustomerIdOrderByIdDesc(Long customerId);
}
