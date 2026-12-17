package com.example.supportticket.service.impl;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.CustomerResponse;
import com.example.supportticket.entity.Customer;
import com.example.supportticket.exception.*;
import com.example.supportticket.mapper.CustomerMapper;
import com.example.supportticket.repository.CustomerRepository;
import com.example.supportticket.service.CustomerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CustomerServiceImpl implements CustomerService {
    private final CustomerRepository repository;
    private final CustomerMapper mapper;

    public CustomerServiceImpl(CustomerRepository repository, CustomerMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public CustomerResponse create(CreateCustomerRequest request) {
        String email = request.email().trim();
        if (repository.existsByEmailIgnoreCase(email))
            throw new DuplicateResourceException("Customer email is already registered");
        return mapper.toResponse(repository.save(new Customer(request.name().trim(), email, request.phone())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return mapper.toResponse(getCustomer(id));
    }

    @Override
    public CustomerResponse update(Long id, UpdateCustomerRequest request) {
        Customer customer = getCustomer(id);
        String email = request.email().trim();
        if (repository.existsByEmailIgnoreCaseAndIdNot(email, id))
            throw new DuplicateResourceException("Customer email is already registered");
        customer.setName(request.name().trim());
        customer.setEmail(email);
        customer.setPhone(request.phone());
        return mapper.toResponse(repository.save(customer));
    }

    private Customer getCustomer(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
    }
}
