package com.example.supportticket.service;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.AgentResponse;

import java.util.List;

public interface SupportAgentService {
    AgentResponse create(CreateAgentRequest request);

    List<AgentResponse> findAll(Boolean active);

    AgentResponse findById(Long id);

    AgentResponse update(Long id, UpdateAgentRequest request);
}
