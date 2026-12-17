package com.example.supportticket.service;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.*;
import com.example.supportticket.enums.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TicketService {
    TicketResponse create(CreateTicketRequest request);

    Page<TicketResponse> findAll(TicketStatus status, TicketPriority priority, Long customerId, Long assignedAgentId, Pageable pageable);

    TicketResponse findById(Long id);

    TicketResponse update(Long id, UpdateTicketRequest request);

    TicketResponse updateStatus(Long id, TicketStatus status);

    TicketResponse assign(Long id, Long agentId);

    TicketCommentResponse addComment(Long ticketId, CreateCommentRequest request);

    List<TicketCommentResponse> getComments(Long ticketId);

    List<TicketHistoryResponse> getHistory(Long ticketId);
}
