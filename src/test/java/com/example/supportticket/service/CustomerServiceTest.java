package com.example.supportticket.service;

import com.example.supportticket.dto.request.CreateCustomerRequest;
import com.example.supportticket.dto.request.UpdateCustomerRequest;
import com.example.supportticket.dto.response.CustomerResponse;
import com.example.supportticket.entity.Customer;
import com.example.supportticket.exception.DuplicateResourceException;
import com.example.supportticket.exception.ResourceNotFoundException;
import com.example.supportticket.mapper.CustomerMapper;
import com.example.supportticket.repository.CustomerRepository;
import com.example.supportticket.service.impl.CustomerServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {
    @Mock
    CustomerRepository repository;
    @Mock
    CustomerMapper mapper;
    @InjectMocks
    CustomerServiceImpl service;

    @Test
    void createsCustomer() {
        var request = new CreateCustomerRequest("Ada Lovelace", "ada@example.com", "123");
        var entity = new Customer("Ada Lovelace", "ada@example.com", "123");
        var response = new CustomerResponse(1L, "Ada Lovelace", "ada@example.com", "123", null, null);
        when(repository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(repository.save(any(Customer.class))).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);
        assertEquals(response, service.create(request));
        verify(repository).save(any(Customer.class));
    }

    @Test
    void rejectsDuplicateEmail() {
        when(repository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> service.create(new CreateCustomerRequest("Ada", "ada@example.com", null)));
        verify(repository, never()).save(any());
    }

    @Test
    void findsById() {
        var customer = new Customer("Ada", "ada@example.com", null);
        when(repository.findById(7L)).thenReturn(Optional.of(customer));
        when(mapper.toResponse(customer)).thenReturn(new CustomerResponse(7L, "Ada", "ada@example.com", null, null, null));
        assertEquals(7L, service.findById(7L).id());
    }

    @Test
    void missingCustomerReturnsNotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(7L));
    }

    @Test
    void updatesCustomer() {
        var customer = new Customer("Old", "old@example.com", null);
        when(repository.findById(1L)).thenReturn(Optional.of(customer));
        when(repository.existsByEmailIgnoreCaseAndIdNot("new@example.com", 1L)).thenReturn(false);
        when(repository.save(customer)).thenReturn(customer);
        when(mapper.toResponse(customer)).thenReturn(new CustomerResponse(1L, "New", "new@example.com", "555", null, null));
        var result = service.update(1L, new UpdateCustomerRequest("New", "new@example.com", "555"));
        assertEquals("new@example.com", result.email());
        assertEquals("New", customer.getName());
    }
}
