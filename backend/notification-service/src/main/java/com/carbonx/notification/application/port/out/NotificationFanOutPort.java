package com.carbonx.notification.application.port.out;

import com.carbonx.notification.application.model.NotificationRecord;

/** Publishes a committed notification to the Redis channel used for multi-instance fan-out. */
public interface NotificationFanOutPort {

    String CHANNEL = "carbonx.notifications";

    void publish(NotificationRecord notification);
}
