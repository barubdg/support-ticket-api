package com.example.supportticket.mapper;

import com.example.supportticket.dto.response.TicketCommentResponse;
import com.example.supportticket.entity.TicketComment;
import org.springframework.stereotype.Component;

@Component
public class TicketCommentMapper {
    public TicketCommentResponse toResponse(TicketComment c) {
        return new TicketCommentResponse(c.getId(), c.getContent(), c.getTicket().getId(),
                c.getAuthorType(), c.getAuthorId(), c.getCreatedAt());
    }
}
