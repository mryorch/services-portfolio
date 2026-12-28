package com.portfolio.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.customer.domain.Customer;
import com.portfolio.customer.domain.CustomerStatus;
import com.portfolio.customer.dto.CustomerRequest;
import com.portfolio.customer.dto.CustomerResponse;
import com.portfolio.customer.repository.CustomerRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock CustomerRepository repository;
    @InjectMocks CustomerService service;

    private final CustomerRequest request =
            new CustomerRequest("Ada", "Lovelace", "ada@example.com", "+353 1 234567", null);

    @Test
    void createsCustomerAsActive() {
        when(repository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(repository.save(any(Customer.class))).thenAnswer(i -> i.getArgument(0));

        CustomerResponse response = service.create(request);

        assertThat(response.email()).isEqualTo("ada@example.com");
        assertThat(response.status()).isEqualTo(CustomerStatus.ACTIVE);
    }

    @Test
    void rejectsDuplicatedEmail() {
        when(repository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(EmailAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void throwsWhenCustomerDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(CustomerNotFoundException.class);
    }
}
