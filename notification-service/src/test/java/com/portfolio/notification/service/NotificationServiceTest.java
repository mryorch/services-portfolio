package com.portfolio.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.notification.client.CustomerClient;
import com.portfolio.notification.client.CustomerSummary;
import com.portfolio.notification.domain.Channel;
import com.portfolio.notification.domain.Notification;
import com.portfolio.notification.domain.NotificationStatus;
import com.portfolio.notification.dto.NotificationRequest;
import com.portfolio.notification.dto.NotificationResponse;
import com.portfolio.notification.repository.NotificationRepository;
import com.portfolio.notification.sender.NotificationSender;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final CustomerClient customerClient = mock(CustomerClient.class);
    private final NotificationSender emailSender = mock(NotificationSender.class);
    private NotificationService service;

    private final UUID customerId = UUID.randomUUID();
    private final NotificationRequest request =
            new NotificationRequest(customerId, Channel.EMAIL, "Bienvenido", "Hola");

    @BeforeEach
    void setUp() {
        when(emailSender.channel()).thenReturn(Channel.EMAIL);
        when(repository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
        service = new NotificationService(repository, customerClient, List.of(emailSender), 3600);
    }

    @Test
    void sendsNotificationToActiveCustomer() {
        when(customerClient.findById(customerId)).thenReturn(
                Optional.of(new CustomerSummary(customerId, "Ada", "Lovelace", "ada@example.com", "ACTIVE")));

        NotificationResponse response = service.create(request);

        assertThat(response.status()).isEqualTo(NotificationStatus.SENT);
        verify(emailSender).send(any(Notification.class));
    }

    @Test
    void rejectsUnknownCustomer() {
        when(customerClient.findById(customerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(NotificationException.class)
                .extracting("reason").isEqualTo(NotificationException.Reason.CUSTOMER_NOT_FOUND);
        verify(emailSender, never()).send(any());
    }

    @Test
    void rejectsBlockedCustomer() {
        when(customerClient.findById(customerId)).thenReturn(
                Optional.of(new CustomerSummary(customerId, "Ada", "Lovelace", "ada@example.com", "BLOCKED")));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(NotificationException.class)
                .extracting("reason").isEqualTo(NotificationException.Reason.CUSTOMER_NOT_ACTIVE);
    }
}
