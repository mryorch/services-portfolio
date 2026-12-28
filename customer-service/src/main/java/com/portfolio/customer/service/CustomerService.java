package com.portfolio.customer.service;

import com.portfolio.customer.domain.Customer;
import com.portfolio.customer.dto.CustomerRequest;
import com.portfolio.customer.dto.CustomerResponse;
import com.portfolio.customer.repository.CustomerRepository;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private static final String CACHE = "customers";

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }
        Customer saved = repository.save(new Customer(
                request.firstName(), request.lastName(), request.email(), request.phone()));
        return CustomerResponse.from(saved);
    }

    @Cacheable(value = CACHE, key = "#id")
    public CustomerResponse getById(UUID id) {
        return repository.findById(id)
                .map(CustomerResponse::from)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    public Page<CustomerResponse> list(Pageable pageable) {
        return repository.findAll(pageable).map(CustomerResponse::from);
    }

    @Transactional
    @CachePut(value = CACHE, key = "#id")
    public CustomerResponse update(UUID id, CustomerRequest request) {
        Customer customer = repository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new EmailAlreadyExistsException(request.email());
        }
        customer.update(request.firstName(), request.lastName(), request.email(), request.phone(), request.status());
        return CustomerResponse.from(customer);
    }

    @Transactional
    @CacheEvict(value = CACHE, key = "#id")
    public void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw new CustomerNotFoundException(id);
        }
        repository.deleteById(id);
    }
}
