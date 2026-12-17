package com.example.supportticket.service.impl;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.AgentResponse;
import com.example.supportticket.entity.SupportAgent;
import com.example.supportticket.exception.*;
import com.example.supportticket.mapper.AgentMapper;
import com.example.supportticket.repository.SupportAgentRepository;
import com.example.supportticket.service.SupportAgentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SupportAgentServiceImpl implements SupportAgentService {
    private final SupportAgentRepository repository;
    private final AgentMapper mapper;

    public SupportAgentServiceImpl(SupportAgentRepository repository, AgentMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public AgentResponse create(CreateAgentRequest request) {
        String email = request.email().trim();
        if (repository.existsByEmailIgnoreCase(email))
            throw new DuplicateResourceException("Agent email is already registered");
        return mapper.toResponse(repository.save(new SupportAgent(request.name().trim(), email, request.active())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentResponse> findAll(Boolean active) {
        return (active == null ? repository.findAll() : repository.findByActive(active)).stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AgentResponse findById(Long id) {
        return mapper.toResponse(getAgent(id));
    }

    @Override
    public AgentResponse update(Long id, UpdateAgentRequest request) {
        SupportAgent agent = getAgent(id);
        String email = request.email().trim();
        if (repository.existsByEmailIgnoreCaseAndIdNot(email, id))
            throw new DuplicateResourceException("Agent email is already registered");
        agent.setName(request.name().trim());
        agent.setEmail(email);
        agent.setActive(request.active());
        return mapper.toResponse(repository.save(agent));
    }

    private SupportAgent getAgent(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Support agent not found: " + id));
    }
}
