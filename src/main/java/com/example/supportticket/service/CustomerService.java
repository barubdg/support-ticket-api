package com.example.supportticket.service;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.CustomerResponse;

import java.util.List;

public interface CustomerService {
    CustomerResponse create(CreateCustomerRequest request);

    List<CustomerResponse> findAll();

    CustomerResponse findById(Long id);

    CustomerResponse update(Long id, UpdateCustomerRequest request);
}
