package com.example.supportticket.entity;

import com.example.supportticket.enums.CommentAuthorType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_comments", indexes = {
        @Index(name = "idx_ticket_comments_ticket_id", columnList = "ticket_id"),
        @Index(name = "idx_ticket_comments_created_at", columnList = "created_at")
})
public class TicketComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_ticket_comments_ticket"))
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(name = "author_type", nullable = false, length = 20)
    private CommentAuthorType authorType;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TicketComment() {
    }

    public TicketComment(String content, Ticket ticket, CommentAuthorType authorType, Long authorId) {
        this.content = content;
        this.ticket = ticket;
        this.authorType = authorType;
        this.authorId = authorId;
    }

    public Long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public CommentAuthorType getAuthorType() {
        return authorType;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
