package com.portfolio.notification.repository;

import com.portfolio.notification.domain.Notification;
import java.util.List;
import org.springframework.data.repository.CrudRepository;

public interface NotificationRepository extends CrudRepository<Notification, String> {
    List<Notification> findByCustomerId(String customerId);
}
