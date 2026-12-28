package com.portfolio.notification.service;

public class NotificationException extends RuntimeException {

    public enum Reason { CUSTOMER_NOT_FOUND, CUSTOMER_NOT_ACTIVE, NOTIFICATION_NOT_FOUND }

    private final Reason reason;

    public NotificationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() { return reason; }
}
