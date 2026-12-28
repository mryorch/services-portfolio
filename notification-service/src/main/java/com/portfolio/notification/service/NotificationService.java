package com.portfolio.notification.service;

import static com.portfolio.notification.service.NotificationException.Reason.*;

import com.portfolio.notification.client.CustomerClient;
import com.portfolio.notification.client.CustomerSummary;
import com.portfolio.notification.domain.Channel;
import com.portfolio.notification.domain.Notification;
import com.portfolio.notification.dto.NotificationRequest;
import com.portfolio.notification.dto.NotificationResponse;
import com.portfolio.notification.repository.NotificationRepository;
import com.portfolio.notification.sender.NotificationSender;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final CustomerClient customerClient;
    private final Map<Channel, NotificationSender> senders = new EnumMap<>(Channel.class);
    private final long ttlSeconds;

    public NotificationService(NotificationRepository repository, CustomerClient customerClient,
                               List<NotificationSender> senderList,
                               @Value("${notifications.ttl-seconds}") long ttlSeconds) {
        this.repository = repository;
        this.customerClient = customerClient;
        this.ttlSeconds = ttlSeconds;
        senderList.forEach(s -> senders.put(s.channel(), s));
    }

    public NotificationResponse create(NotificationRequest request) {
        CustomerSummary customer = customerClient.findById(request.customerId())
                .orElseThrow(() -> new NotificationException(CUSTOMER_NOT_FOUND,
                        "Cliente no encontrado: " + request.customerId()));
        if (!"ACTIVE".equals(customer.status())) {
            throw new NotificationException(CUSTOMER_NOT_ACTIVE,
                    "El cliente no está activo, no se puede notificar: " + customer.id());
        }

        Notification notification = repository.save(new Notification(
                request.customerId().toString(), request.channel(),
                request.subject(), request.message(), ttlSeconds));

        try {
            senders.get(request.channel()).send(notification);
            notification.markSent();
        } catch (RuntimeException ex) {
            log.error("Fallo enviando notificación {}", notification.getId(), ex);
            notification.markFailed();
        }
        return NotificationResponse.from(repository.save(notification));
    }

    public List<NotificationResponse> findByCustomer(String customerId) {
        return repository.findByCustomerId(customerId).stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .map(NotificationResponse::from)
                .toList();
    }

    public NotificationResponse markAsRead(String id) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new NotificationException(NOTIFICATION_NOT_FOUND,
                        "Notificación no encontrada: " + id));
        notification.markRead();
        return NotificationResponse.from(repository.save(notification));
    }
}
