package com.example.supportticket.mapper;

import com.example.supportticket.dto.response.AgentResponse;
import com.example.supportticket.entity.SupportAgent;
import org.springframework.stereotype.Component;

@Component
public class AgentMapper {
    public AgentResponse toResponse(SupportAgent a) {
        return new AgentResponse(a.getId(), a.getName(), a.getEmail(), a.getActive(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
