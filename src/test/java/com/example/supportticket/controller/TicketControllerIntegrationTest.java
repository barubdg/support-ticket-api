package com.example.supportticket.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TicketControllerIntegrationTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper objectMapper;
    long customerId;
    long agentId;
    String customerEmail;

    @BeforeEach
    void createReferenceData() throws Exception {
        customerEmail = "integration-" + java.util.UUID.randomUUID() + "@example.com";
        String customer = mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Integration Customer\",\"email\":\"" + customerEmail + "\",\"phone\":\"555\"}"))
                .andReturn().getResponse().getContentAsString();
        JsonNode c = objectMapper.readTree(customer);
        customerId = c.path("id").asLong();
        String agent = mvc.perform(post("/api/v1/agents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Integration Agent\",\"email\":\"agent-" + java.util.UUID.randomUUID() + "@example.com\",\"active\":true}"))
                .andReturn().getResponse().getContentAsString();
        agentId = objectMapper.readTree(agent).path("id").asLong();
    }

    private long createTicket(String title, String priority, Long assignedAgent) throws Exception {
        String body = "{\"title\":\"" + title + "\",\"description\":\"Integration description\",\"customerId\":" + customerId +
                ",\"priority\":\"" + priority + "\"" + (assignedAgent == null ? "" : ",\"assignedAgentId\":" + assignedAgent) + "}";
        String response = mvc.perform(post("/api/v1/tickets").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("id").asLong();
    }

    @Test
    void createsFiltersAndPaginatesTickets() throws Exception {
        long first = createTicket("First ticket", "HIGH", agentId);
        createTicket("Second ticket", "LOW", null);
        mvc.perform(get("/api/v1/tickets").param("status", "OPEN").param("priority", "HIGH")
                        .param("customerId", String.valueOf(customerId)).param("assignedAgentId", String.valueOf(agentId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(first));
        mvc.perform(get("/api/v1/tickets").param("customerId", String.valueOf(customerId)).param("page", "0").param("size", "1").param("sort", "createdAt,desc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(1)).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void validatesRequestsAndReturnsStructuredErrors() throws Exception {
        mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request")).andExpect(jsonPath("$.path").value("/api/v1/customers"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void rejectsDuplicateCustomerEmailWithConflict() throws Exception {
        mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Duplicate\",\"email\":\"" + customerEmail.toUpperCase(java.util.Locale.ROOT) + "\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void rejectsInvalidStatusTransition() throws Exception {
        long id = createTicket("Status ticket", "MEDIUM", null);
        mvc.perform(patch("/api/v1/tickets/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OPEN\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("not allowed")));
    }

    @Test
    void tracksCommentsAndHistoryAndBlocksCommentsWhenClosed() throws Exception {
        long id = createTicket("Audit ticket", "MEDIUM", null);
        mvc.perform(post("/api/v1/tickets/" + id + "/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Customer update\",\"authorType\":\"CUSTOMER\",\"authorId\":" + customerId + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.content").value("Customer update"));
        mvc.perform(get("/api/v1/tickets/" + id + "/comments")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].authorType").value("CUSTOMER"));
        mvc.perform(get("/api/v1/tickets/" + id + "/history")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("CREATED"));
        mvc.perform(patch("/api/v1/tickets/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CLOSED\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/tickets/" + id + "/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Blocked\",\"authorType\":\"CUSTOMER\",\"authorId\":" + customerId + "}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Closed tickets")));
    }
}
