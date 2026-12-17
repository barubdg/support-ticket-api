package com.example.supportticket.dto.response;

import java.time.LocalDateTime;

public record CustomerResponse(Long id, String name, String email, String phone,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {
}
