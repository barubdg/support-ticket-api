package com.example.supportticket.dto.response;

import com.example.supportticket.enums.TicketPriority;
import com.example.supportticket.enums.TicketStatus;

import java.time.LocalDateTime;

public record TicketResponse(Long id, String title, String description,
                             TicketPriority priority, TicketStatus status, Long customerId, String customerName,
                             Long assignedAgentId, String assignedAgentName, LocalDateTime createdAt,
                             LocalDateTime updatedAt) {
}
