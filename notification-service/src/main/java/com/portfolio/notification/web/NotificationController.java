package com.portfolio.notification.web;

import com.portfolio.notification.dto.NotificationRequest;
import com.portfolio.notification.dto.NotificationResponse;
import com.portfolio.notification.service.NotificationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping("/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse send(@Valid @RequestBody NotificationRequest request) {
        return service.create(request);
    }

    @GetMapping("/customers/{customerId}/notifications")
    public List<NotificationResponse> byCustomer(@PathVariable UUID customerId) {
        return service.findByCustomer(customerId.toString());
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationResponse markAsRead(@PathVariable String id) {
        return service.markAsRead(id);
    }
}
