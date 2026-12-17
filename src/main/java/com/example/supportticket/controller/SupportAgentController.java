package com.example.supportticket.controller;

import com.example.supportticket.dto.request.*;
import com.example.supportticket.dto.response.AgentResponse;
import com.example.supportticket.service.SupportAgentService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/agents")
public class SupportAgentController {
    private final SupportAgentService service;

    public SupportAgentController(SupportAgentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AgentResponse> create(@Valid @RequestBody CreateAgentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public List<AgentResponse> findAll(@RequestParam(required = false) Boolean active) {
        return service.findAll(active);
    }

    @GetMapping("/{id}")
    public AgentResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public AgentResponse update(@PathVariable Long id, @Valid @RequestBody UpdateAgentRequest request) {
        return service.update(id, request);
    }
}
