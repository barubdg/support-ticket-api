package com.example.supportticket.service.impl;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.*;
import com.example.supportticket.entity.*;
import com.example.supportticket.enums.*;
import com.example.supportticket.exception.*;
import com.example.supportticket.mapper.*;
import com.example.supportticket.repository.*;
import com.example.supportticket.service.TicketService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class TicketServiceImpl implements TicketService {
    private final TicketRepository tickets;
    private final CustomerRepository customers;
    private final SupportAgentRepository agents;
    private final TicketCommentRepository comments;
    private final TicketHistoryRepository history;
    private final TicketMapper ticketMapper;
    private final TicketCommentMapper commentMapper;
    private final TicketHistoryMapper historyMapper;

    public TicketServiceImpl(TicketRepository tickets, CustomerRepository customers,
                             SupportAgentRepository agents, TicketCommentRepository comments, TicketHistoryRepository history,
                             TicketMapper ticketMapper, TicketCommentMapper commentMapper, TicketHistoryMapper historyMapper) {
        this.tickets = tickets;
        this.customers = customers;
        this.agents = agents;
        this.comments = comments;
        this.history = history;
        this.ticketMapper = ticketMapper;
        this.commentMapper = commentMapper;
        this.historyMapper = historyMapper;
    }

    @Override
    public TicketResponse create(CreateTicketRequest request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + request.customerId()));
        SupportAgent agent = request.assignedAgentId() == null ? null : findAssignableAgent(request.assignedAgentId());
        Ticket ticket = tickets.save(new Ticket(request.title().trim(), request.description(),
                request.priority() == null ? TicketPriority.MEDIUM : request.priority(), TicketStatus.OPEN, customer, agent));
        history.save(new TicketHistory(ticket, TicketEventType.CREATED, null, TicketStatus.OPEN.name(), "Ticket created"));
        if (agent != null)
            history.save(new TicketHistory(ticket, TicketEventType.ASSIGNED, null, agent.getId().toString(), "Ticket assigned to agent " + agent.getId()));
        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TicketResponse> findAll(TicketStatus status, TicketPriority priority, Long customerId,
                                        Long assignedAgentId, Pageable pageable) {
        Specification<Ticket> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (priority != null) predicates.add(cb.equal(root.get("priority"), priority));
            if (customerId != null) predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            if (assignedAgentId != null) predicates.add(cb.equal(root.get("assignedAgent").get("id"), assignedAgentId));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return tickets.findAll(spec, pageable).map(ticketMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse findById(Long id) {
        return ticketMapper.toResponse(getTicket(id));
    }

    @Override
    public TicketResponse update(Long id, UpdateTicketRequest request) {
        Ticket ticket = getTicket(id);
        ensureNotClosed(ticket);
        TicketPriority oldPriority = ticket.getPriority();
        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description());
        ticket.setPriority(request.priority());
        tickets.save(ticket);
        if (oldPriority != request.priority()) history.save(new TicketHistory(ticket, TicketEventType.PRIORITY_CHANGED,
                oldPriority.name(), request.priority().name(), "Ticket priority changed"));
        history.save(new TicketHistory(ticket, TicketEventType.UPDATED, null, null, "Ticket details updated"));
        return ticketMapper.toResponse(ticket);
    }

    @Override
    public TicketResponse updateStatus(Long id, TicketStatus newStatus) {
        Ticket ticket = getTicket(id);
        TicketStatus old = ticket.getStatus();
        if (old == newStatus || !isAllowed(old, newStatus))
            throw new InvalidStatusTransitionException("Status transition from " + old + " to " + newStatus + " is not allowed");
        ticket.setStatus(newStatus);
        tickets.save(ticket);
        history.save(new TicketHistory(ticket, TicketEventType.STATUS_CHANGED, old.name(), newStatus.name(),
                "Ticket status changed from " + old + " to " + newStatus));
        return ticketMapper.toResponse(ticket);
    }

    private boolean isAllowed(TicketStatus from, TicketStatus to) {
        return switch (from) {
            case OPEN ->
                    to == TicketStatus.IN_PROGRESS || to == TicketStatus.WAITING_FOR_CUSTOMER || to == TicketStatus.RESOLVED || to == TicketStatus.CLOSED;
            case IN_PROGRESS ->
                    to == TicketStatus.WAITING_FOR_CUSTOMER || to == TicketStatus.RESOLVED || to == TicketStatus.CLOSED || to == TicketStatus.OPEN;
            case WAITING_FOR_CUSTOMER ->
                    to == TicketStatus.IN_PROGRESS || to == TicketStatus.RESOLVED || to == TicketStatus.CLOSED;
            case RESOLVED -> to == TicketStatus.CLOSED || to == TicketStatus.IN_PROGRESS;
            case CLOSED -> false;
        };
    }

    @Override
    public TicketResponse assign(Long id, Long agentId) {
        Ticket ticket = getTicket(id);
        ensureNotClosed(ticket);
        SupportAgent previous = ticket.getAssignedAgent();
        SupportAgent next = agentId == null ? null : findAssignableAgent(agentId);
        Long previousId = previous == null ? null : previous.getId();
        Long nextId = next == null ? null : next.getId();
        if (java.util.Objects.equals(previousId, nextId)) return ticketMapper.toResponse(ticket);
        ticket.setAssignedAgent(next);
        tickets.save(ticket);
        TicketEventType event = next == null ? TicketEventType.UNASSIGNED : TicketEventType.ASSIGNED;
        history.save(new TicketHistory(ticket, event, previousId == null ? null : previousId.toString(),
                nextId == null ? null : nextId.toString(), next == null ? "Ticket unassigned" : "Ticket assigned to agent " + nextId));
        return ticketMapper.toResponse(ticket);
    }

    @Override
    public TicketCommentResponse addComment(Long ticketId, CreateCommentRequest request) {
        Ticket ticket = getTicket(ticketId);
        ensureNotClosed(ticket);
        boolean authorExists = request.authorType() == CommentAuthorType.CUSTOMER
                ? customers.existsById(request.authorId()) : agents.existsById(request.authorId());
        if (!authorExists) throw new ResourceNotFoundException(
                (request.authorType() == CommentAuthorType.CUSTOMER ? "Customer" : "Support agent") + " author not found: " + request.authorId());
        return commentMapper.toResponse(comments.save(new TicketComment(request.content(), ticket, request.authorType(), request.authorId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketCommentResponse> getComments(Long ticketId) {
        ensureTicketExists(ticketId);
        return comments.findAllByTicketIdOrderByCreatedAtAsc(ticketId).stream().map(commentMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketHistoryResponse> getHistory(Long ticketId) {
        ensureTicketExists(ticketId);
        return history.findAllByTicketIdOrderByCreatedAtAsc(ticketId).stream().map(historyMapper::toResponse).toList();
    }

    private Ticket getTicket(Long id) {
        return tickets.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + id));
    }

    private void ensureTicketExists(Long id) {
        if (!tickets.existsById(id)) throw new ResourceNotFoundException("Ticket not found: " + id);
    }

    private void ensureNotClosed(Ticket ticket) {
        if (ticket.getStatus() == TicketStatus.CLOSED)
            throw new BusinessRuleException("Closed tickets cannot be modified");
    }

    private SupportAgent findAssignableAgent(Long id) {
        SupportAgent agent = agents.findById(id).orElseThrow(() -> new ResourceNotFoundException("Support agent not found: " + id));
        if (!Boolean.TRUE.equals(agent.getActive()))
            throw new InvalidTicketAssignmentException("Inactive support agents cannot be assigned");
        return agent;
    }
}
