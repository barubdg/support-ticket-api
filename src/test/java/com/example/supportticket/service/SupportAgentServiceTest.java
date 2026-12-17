package com.example.supportticket.service;

import com.example.supportticket.dto.request.CreateAgentRequest;
import com.example.supportticket.dto.request.UpdateAgentRequest;
import com.example.supportticket.dto.response.AgentResponse;
import com.example.supportticket.entity.SupportAgent;
import com.example.supportticket.exception.DuplicateResourceException;
import com.example.supportticket.mapper.AgentMapper;
import com.example.supportticket.repository.SupportAgentRepository;
import com.example.supportticket.service.impl.SupportAgentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupportAgentServiceTest {
    @Mock
    SupportAgentRepository repository;
    @Mock
    AgentMapper mapper;
    @InjectMocks
    SupportAgentServiceImpl service;

    @Test
    void createsAgent() {
        var agent = new SupportAgent("Grace", "grace@example.com", true);
        when(repository.existsByEmailIgnoreCase("grace@example.com")).thenReturn(false);
        when(repository.save(any(SupportAgent.class))).thenReturn(agent);
        when(mapper.toResponse(agent)).thenReturn(new AgentResponse(1L, "Grace", "grace@example.com", true, null, null));
        assertTrue(service.create(new CreateAgentRequest("Grace", "grace@example.com", true)).active());
    }

    @Test
    void rejectsDuplicateEmail() {
        when(repository.existsByEmailIgnoreCase("grace@example.com")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> service.create(new CreateAgentRequest("Grace", "grace@example.com", true)));
    }

    @Test
    void filtersActiveAgents() {
        var agent = new SupportAgent("Grace", "grace@example.com", true);
        when(repository.findByActive(true)).thenReturn(List.of(agent));
        when(mapper.toResponse(agent)).thenReturn(new AgentResponse(1L, "Grace", "grace@example.com", true, null, null));
        assertEquals(1, service.findAll(true).size());
        verify(repository).findByActive(true);
    }

    @Test
    void updatesAgent() {
        var agent = new SupportAgent("Old", "old@example.com", false);
        when(repository.findById(2L)).thenReturn(Optional.of(agent));
        when(repository.existsByEmailIgnoreCaseAndIdNot("new@example.com", 2L)).thenReturn(false);
        when(repository.save(agent)).thenReturn(agent);
        when(mapper.toResponse(agent)).thenReturn(new AgentResponse(2L, "New", "new@example.com", true, null, null));
        assertTrue(service.update(2L, new UpdateAgentRequest("New", "new@example.com", true)).active());
        assertEquals("New", agent.getName());
    }
}
