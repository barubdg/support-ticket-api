package com.example.supportticket.dto.response;

import com.example.supportticket.enums.CommentAuthorType;

import java.time.LocalDateTime;

public record TicketCommentResponse(Long id, String content, Long ticketId,
                                    CommentAuthorType authorType, Long authorId, LocalDateTime createdAt) {
}
