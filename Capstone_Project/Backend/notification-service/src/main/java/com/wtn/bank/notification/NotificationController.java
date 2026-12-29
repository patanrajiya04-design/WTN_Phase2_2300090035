package com.wtn.bank.notification;

import com.wtn.bank.common.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NotificationController {

    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/notifications")
    public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return notifications.findTop50ByCustomerIdOrderByIdDesc(CurrentUser.of(jwt).id());
    }
}
