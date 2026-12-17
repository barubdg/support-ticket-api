package com.example.supportticket.mapper;

import com.example.supportticket.dto.response.TicketResponse;
import com.example.supportticket.entity.Ticket;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {
    public TicketResponse toResponse(Ticket t) {
        return new TicketResponse(t.getId(), t.getTitle(), t.getDescription(), t.getPriority(), t.getStatus(),
                t.getCustomer().getId(), t.getCustomer().getName(),
                t.getAssignedAgent() == null ? null : t.getAssignedAgent().getId(),
                t.getAssignedAgent() == null ? null : t.getAssignedAgent().getName(),
                t.getCreatedAt(), t.getUpdatedAt());
    }
}
