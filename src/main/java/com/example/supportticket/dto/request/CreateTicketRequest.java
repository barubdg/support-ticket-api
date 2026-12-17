package com.example.supportticket.dto.request;

import com.example.supportticket.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank String description,
        @NotNull Long customerId,
        TicketPriority priority,
        Long assignedAgentId) {
}
