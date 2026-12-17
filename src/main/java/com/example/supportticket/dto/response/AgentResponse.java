package com.example.supportticket.dto.response;

import java.time.LocalDateTime;

public record AgentResponse(Long id, String name, String email, Boolean active,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {
}
