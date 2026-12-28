package com.portfolio.notification.client;

import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Cliente HTTP hacia customer-service. */
@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(RestClient.Builder builder, @Value("${customer-service.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public Optional<CustomerSummary> findById(UUID id) {
        return Optional.ofNullable(restClient.get()
                .uri("/api/v1/customers/{id}", id)
                .exchange((req, res) -> {
                    if (res.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                        return null;
                    }
                    if (res.getStatusCode().isError()) {
                        throw new CustomerServiceUnavailableException(
                                "customer-service respondió " + res.getStatusCode());
                    }
                    return res.bodyTo(CustomerSummary.class);
                }));
    }
}
