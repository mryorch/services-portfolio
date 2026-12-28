package com.portfolio.notification.client;

public class CustomerServiceUnavailableException extends RuntimeException {
    public CustomerServiceUnavailableException(String message) { super(message); }
    public CustomerServiceUnavailableException(String message, Throwable cause) { super(message, cause); }
}
