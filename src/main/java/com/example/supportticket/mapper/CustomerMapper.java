package com.example.supportticket.mapper;

import com.example.supportticket.dto.response.CustomerResponse;
import com.example.supportticket.entity.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {
    public CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
