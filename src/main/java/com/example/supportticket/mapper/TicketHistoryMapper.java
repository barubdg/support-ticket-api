package com.example.supportticket.mapper;

import com.example.supportticket.dto.response.TicketHistoryResponse;
import com.example.supportticket.entity.TicketHistory;
import org.springframework.stereotype.Component;

@Component
public class TicketHistoryMapper {
    public TicketHistoryResponse toResponse(TicketHistory h) {
        return new TicketHistoryResponse(h.getId(), h.getTicket().getId(), h.getEventType(),
                h.getPreviousValue(), h.getNewValue(), h.getDescription(), h.getCreatedAt());
    }
}
