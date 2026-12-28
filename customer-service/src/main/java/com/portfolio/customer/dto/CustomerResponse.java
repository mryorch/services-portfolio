package com.portfolio.customer.dto;

import com.portfolio.customer.domain.Customer;
import com.portfolio.customer.domain.CustomerStatus;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Serializable porque se cachea en Redis. */
public record CustomerResponse(
        UUID id, String firstName, String lastName, String email, String phone,
        CustomerStatus status, Instant createdAt, Instant updatedAt) implements Serializable {

    public static CustomerResponse from(Customer c) {
        return new CustomerResponse(c.getId(), c.getFirstName(), c.getLastName(), c.getEmail(),
                c.getPhone(), c.getStatus(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
