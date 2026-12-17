package com.example.supportticket.controller;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.*;
import com.example.supportticket.enums.*;
import com.example.supportticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody CreateTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public Page<TicketResponse> findAll(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long assignedAgentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        if (page < 0 || size < 1 || size > 200)
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 200");
        String[] parts = sort.split(",", 2);
        Sort.Direction direction = parts.length == 2 ? Sort.Direction.fromString(parts[1]) : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, parts[0]));
        return service.findAll(status, priority, customerId, assignedAgentId, pageable);
    }

    @GetMapping("/{id}")
    public TicketResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public TicketResponse update(@PathVariable Long id, @Valid @RequestBody UpdateTicketRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateTicketStatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/assignment")
    public TicketResponse assign(@PathVariable Long id, @RequestBody AssignTicketRequest request) {
        return service.assign(id, request.agentId());
    }

    @PostMapping("/{ticketId}/comments")
    public ResponseEntity<TicketCommentResponse> addComment(
            @PathVariable Long ticketId, @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addComment(ticketId, request));
    }

    @GetMapping("/{ticketId}/comments")
    public List<TicketCommentResponse> getComments(@PathVariable Long ticketId) {
        return service.getComments(ticketId);
    }

    @GetMapping("/{ticketId}/history")
    public List<TicketHistoryResponse> getHistory(@PathVariable Long ticketId) {
        return service.getHistory(ticketId);
    }
}
