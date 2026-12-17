package com.example.supportticket.service;

import com.example.supportticket.dto.request.CreateCommentRequest;
import com.example.supportticket.dto.request.CreateTicketRequest;
import com.example.supportticket.dto.request.UpdateTicketRequest;
import com.example.supportticket.dto.response.TicketCommentResponse;
import com.example.supportticket.dto.response.TicketResponse;
import com.example.supportticket.entity.*;
import com.example.supportticket.enums.*;
import com.example.supportticket.exception.*;
import com.example.supportticket.mapper.*;
import com.example.supportticket.repository.*;
import com.example.supportticket.service.impl.TicketServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
    @Mock
    TicketRepository tickets;
    @Mock
    CustomerRepository customers;
    @Mock
    SupportAgentRepository agents;
    @Mock
    TicketCommentRepository comments;
    @Mock
    TicketHistoryRepository history;
    @Mock
    TicketMapper ticketMapper;
    @Mock
    TicketCommentMapper commentMapper;
    @Mock
    TicketHistoryMapper historyMapper;
    @InjectMocks
    TicketServiceImpl service;

    Ticket ticket;
    Customer customer;
    SupportAgent agent;

    @BeforeEach
    void setUp() {
        ticket = mock(Ticket.class);
        customer = mock(Customer.class);
        agent = mock(SupportAgent.class);
    }

    @Test
    void createsOpenTicketAndCreatedHistory() {
        when(customers.findById(3L)).thenReturn(Optional.of(customer));
        when(tickets.save(any(Ticket.class))).thenReturn(ticket);
        when(ticketMapper.toResponse(ticket)).thenReturn(
                new TicketResponse(9L, "Login", "Cannot login", TicketPriority.MEDIUM, TicketStatus.OPEN, 3L, "Customer", null, null, null, null));

        var result = service.create(new CreateTicketRequest("Login", "Cannot login", 3L, null, null));

        assertEquals(TicketStatus.OPEN, result.status());
        ArgumentCaptor<TicketHistory> event = ArgumentCaptor.forClass(TicketHistory.class);
        verify(history).save(event.capture());
        assertEquals(TicketEventType.CREATED, event.getValue().getEventType());
    }

    @Test
    void createsTicketWithAssignedActiveAgentAndRecordsBothHistoryEvents() {
        when(customers.findById(3L)).thenReturn(Optional.of(customer));
        when(agents.findById(5L)).thenReturn(Optional.of(agent));
        when(agent.getActive()).thenReturn(true);
        when(agent.getId()).thenReturn(5L);
        when(tickets.save(any(Ticket.class))).thenReturn(ticket);
        when(ticketMapper.toResponse(ticket)).thenReturn(
                new TicketResponse(9L, "Login", "Cannot login", TicketPriority.HIGH, TicketStatus.OPEN, 3L, "Customer", 5L, "Agent", null, null));

        var result = service.create(new CreateTicketRequest("Login", "Cannot login", 3L, TicketPriority.HIGH, 5L));

        assertEquals(5L, result.assignedAgentId());
        ArgumentCaptor<TicketHistory> events = ArgumentCaptor.forClass(TicketHistory.class);
        verify(history, times(2)).save(events.capture());
        List<TicketHistory> savedEvents = events.getAllValues();
        assertEquals(TicketEventType.CREATED, savedEvents.get(0).getEventType());
        assertEquals(TicketEventType.ASSIGNED, savedEvents.get(1).getEventType());
        assertEquals("5", savedEvents.get(1).getNewValue());
    }

    @Test
    void missingCustomerPreventsCreation() {
        when(customers.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.create(new CreateTicketRequest("Title", "Description", 404L, null, null)));
        verify(tickets, never()).save(any());
    }

    @Test
    void permitsValidStatusTransitionAndAuditsIt() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        when(tickets.save(ticket)).thenReturn(ticket);
        when(ticketMapper.toResponse(ticket)).thenReturn(null);

        service.updateStatus(1L, TicketStatus.IN_PROGRESS);

        verify(ticket).setStatus(TicketStatus.IN_PROGRESS);
        ArgumentCaptor<TicketHistory> event = ArgumentCaptor.forClass(TicketHistory.class);
        verify(history).save(event.capture());
        assertEquals(TicketEventType.STATUS_CHANGED, event.getValue().getEventType());
        assertEquals("OPEN", event.getValue().getPreviousValue());
        assertEquals("IN_PROGRESS", event.getValue().getNewValue());
    }

    @Test
    void rejectsInvalidAndSameStatusTransitions() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.CLOSED);
        assertThrows(InvalidStatusTransitionException.class, () -> service.updateStatus(1L, TicketStatus.OPEN));

        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        assertThrows(InvalidStatusTransitionException.class, () -> service.updateStatus(1L, TicketStatus.OPEN));
    }

    @Test
    void reopensResolvedTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.RESOLVED);
        when(tickets.save(ticket)).thenReturn(ticket);
        when(ticketMapper.toResponse(ticket)).thenReturn(null);

        service.updateStatus(1L, TicketStatus.IN_PROGRESS);
        verify(ticket).setStatus(TicketStatus.IN_PROGRESS);
    }

    @Test
    void updatesTicketDetailsAndAuditsPriorityChange() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        when(ticket.getPriority()).thenReturn(TicketPriority.LOW);
        when(tickets.save(ticket)).thenReturn(ticket);
        when(ticketMapper.toResponse(ticket)).thenReturn(null);

        service.update(1L, new UpdateTicketRequest("New title", "New desc", TicketPriority.CRITICAL));

        verify(ticket).setTitle("New title");
        verify(ticket).setDescription("New desc");
        verify(ticket).setPriority(TicketPriority.CRITICAL);
        ArgumentCaptor<TicketHistory> events = ArgumentCaptor.forClass(TicketHistory.class);
        verify(history, times(2)).save(events.capture());
        assertEquals(TicketEventType.PRIORITY_CHANGED, events.getAllValues().get(0).getEventType());
        assertEquals("LOW", events.getAllValues().get(0).getPreviousValue());
        assertEquals("URGENT", events.getAllValues().get(0).getNewValue());
        assertEquals(TicketEventType.UPDATED, events.getAllValues().get(1).getEventType());
    }

    @Test
    void assignsActiveAgent() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        when(ticket.getAssignedAgent()).thenReturn(null);
        when(agents.findById(5L)).thenReturn(Optional.of(agent));
        when(agent.getActive()).thenReturn(true);
        when(agent.getId()).thenReturn(5L);
        when(tickets.save(ticket)).thenReturn(ticket);

        service.assign(1L, 5L);

        verify(ticket).setAssignedAgent(agent);
        ArgumentCaptor<TicketHistory> event = ArgumentCaptor.forClass(TicketHistory.class);
        verify(history).save(event.capture());
        assertEquals(TicketEventType.ASSIGNED, event.getValue().getEventType());
    }

    @Test
    void unassignsAgentAndAuditsEvent() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.IN_PROGRESS);
        when(ticket.getAssignedAgent()).thenReturn(agent);
        when(agent.getId()).thenReturn(5L);
        when(tickets.save(ticket)).thenReturn(ticket);

        service.assign(1L, null);

        verify(ticket).setAssignedAgent(null);
        ArgumentCaptor<TicketHistory> event = ArgumentCaptor.forClass(TicketHistory.class);
        verify(history).save(event.capture());
        assertEquals(TicketEventType.UNASSIGNED, event.getValue().getEventType());
        assertEquals("5", event.getValue().getPreviousValue());
        assertNull(event.getValue().getNewValue());
    }

    @Test
    void rejectsMissingOrInactiveAgent() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        when(ticket.getAssignedAgent()).thenReturn(null);
        when(agents.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.assign(1L, 99L));

        when(agents.findById(8L)).thenReturn(Optional.of(agent));
        when(agent.getActive()).thenReturn(false);
        assertThrows(InvalidTicketAssignmentException.class, () -> service.assign(1L, 8L));
    }

    @Test
    void blocksAssignmentToClosedTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.CLOSED);
        assertThrows(BusinessRuleException.class, () -> service.assign(1L, 5L));
        verifyNoInteractions(agents);
    }

    @Test
    void addsCustomerAndAgentComments() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        when(customers.existsById(3L)).thenReturn(true);
        var savedCustomerComment = mock(TicketComment.class);
        when(comments.save(any(TicketComment.class))).thenReturn(savedCustomerComment);
        var expectedCustomer = new TicketCommentResponse(2L, "Please help", 1L, CommentAuthorType.CUSTOMER, 3L, null);
        when(commentMapper.toResponse(savedCustomerComment)).thenReturn(expectedCustomer);
        assertEquals(expectedCustomer, service.addComment(1L, new CreateCommentRequest("Please help", CommentAuthorType.CUSTOMER, 3L)));

        when(agents.existsById(5L)).thenReturn(true);
        var savedAgentComment = mock(TicketComment.class);
        when(comments.save(any(TicketComment.class))).thenReturn(savedAgentComment);
        var expectedAgent = new TicketCommentResponse(3L, "Investigating", 1L, CommentAuthorType.AGENT, 5L, null);
        when(commentMapper.toResponse(savedAgentComment)).thenReturn(expectedAgent);
        assertEquals(expectedAgent, service.addComment(1L, new CreateCommentRequest("Investigating", CommentAuthorType.AGENT, 5L)));
    }

    @Test
    void rejectsCommentWhenAuthorDoesNotExist() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.OPEN);
        when(agents.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> service.addComment(1L, new CreateCommentRequest("Hello", CommentAuthorType.AGENT, 99L)));
        verifyNoInteractions(comments);
    }

    @Test
    void rejectsCommentForClosedTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.CLOSED);
        assertThrows(BusinessRuleException.class,
                () -> service.addComment(1L, new CreateCommentRequest("No", CommentAuthorType.CUSTOMER, 3L)));
        verifyNoInteractions(comments);
    }

    @Test
    void rejectsUpdateOfClosedTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticket.getStatus()).thenReturn(TicketStatus.CLOSED);
        assertThrows(BusinessRuleException.class,
                () -> service.update(1L, new UpdateTicketRequest("Title", "Description", TicketPriority.HIGH)));
    }
}
