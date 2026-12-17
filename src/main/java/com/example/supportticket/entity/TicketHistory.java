package com.example.supportticket.entity;

import com.example.supportticket.enums.TicketEventType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_history", indexes = {
        @Index(name = "idx_ticket_history_ticket_id", columnList = "ticket_id"),
        @Index(name = "idx_ticket_history_created_at", columnList = "created_at")
})
public class TicketHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_ticket_history_ticket"))
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private TicketEventType eventType;

    @Column(name = "previous_value", length = 255)
    private String previousValue;

    @Column(name = "new_value", length = 255)
    private String newValue;

    @Column(nullable = false, length = 500)
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TicketHistory() {
    }

    public TicketHistory(Ticket ticket, TicketEventType eventType, String previousValue,
                         String newValue, String description) {
        this.ticket = ticket;
        this.eventType = eventType;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public TicketEventType getEventType() {
        return eventType;
    }

    public String getPreviousValue() {
        return previousValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
