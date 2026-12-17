package com.example.supportticket.dto.response;

import com.example.supportticket.enums.TicketEventType;

import java.time.LocalDateTime;

public record TicketHistoryResponse(Long id, Long ticketId, TicketEventType eventType,
                                    String previousValue, String newValue, String description,
                                    LocalDateTime createdAt) {
}
