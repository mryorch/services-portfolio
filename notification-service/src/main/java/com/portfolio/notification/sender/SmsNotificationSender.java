package com.portfolio.notification.sender;

import com.portfolio.notification.domain.Channel;
import com.portfolio.notification.domain.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SmsNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationSender.class);

    @Override
    public Channel channel() {
        return Channel.SMS;
    }

    @Override
    public void send(Notification notification) {
        // Simulación: aquí iría la integración con el proveedor (SES, Twilio, FCM...)
        log.info("[SMS] -> cliente={} asunto='{}'", notification.getCustomerId(), notification.getSubject());
    }
}
