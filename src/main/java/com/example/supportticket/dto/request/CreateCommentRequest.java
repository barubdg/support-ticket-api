package com.example.supportticket.dto.request;

import com.example.supportticket.enums.CommentAuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCommentRequest(
        @NotBlank String content,
        @NotNull CommentAuthorType authorType,
        @NotNull Long authorId) {
}
