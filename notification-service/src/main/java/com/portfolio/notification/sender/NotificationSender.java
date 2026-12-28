package com.portfolio.notification.sender;

import com.portfolio.notification.domain.Channel;
import com.portfolio.notification.domain.Notification;

/** Un sender por canal (patrón Strategy). Para integrar un proveedor real basta con cambiar la implementación. */
public interface NotificationSender {
    Channel channel();
    void send(Notification notification);
}
