package com.guyrotshild.endpointguard.api;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

/** End-to-end tests through the HTTP layer, against an in-memory H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
class EndpointGuardApiTest {

    @Autowired
    private MockMvc mvc;

    private long registerAgent() throws Exception {
        String body = """
                {"hostname": "%s", "os": "Windows 11", "agentVersion": "1.4.2"}
                """.formatted("host-" + UUID.randomUUID());
        MvcResult result = mvc.perform(post("/api/agents").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ONLINE"))
                .andExpect(jsonPath("$.policyName").value("default"))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String event(String type, String severity, String aiTool) {
        String tool = aiTool == null ? "null" : "\"" + aiTool + "\"";
        return """
                {"type": "%s", "severity": "%s", "processName": "proc.exe", "aiTool": %s}
                """.formatted(type, severity, tool);
    }

    @Test
    void reRegisteringTheSameHostnameUpdatesTheExistingAgent() throws Exception {
        String hostname = "host-" + UUID.randomUUID();
        String first = """
                {"hostname": "%s", "os": "Windows 10", "agentVersion": "1.0.0"}
                """.formatted(hostname);
        String second = """
                {"hostname": "%s", "os": "Windows 11", "agentVersion": "1.1.0"}
                """.formatted(hostname);

        mvc.perform(post("/api/agents").contentType(MediaType.APPLICATION_JSON).content(first))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/agents").contentType(MediaType.APPLICATION_JSON).content(second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.os").value("Windows 11"))
                .andExpect(jsonPath("$.agentVersion").value("1.1.0"));
    }

    @Test
    void highSeverityRansomwareIsBlockedByDefaultPolicy() throws Exception {
        long agentId = registerAgent();

        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content(event("RANSOMWARE_ATTEMPT", "HIGH", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.action").value("BLOCKED"))
                .andExpect(jsonPath("$.agentStatus").value("ONLINE"));
    }

    @Test
    void criticalThreatIsolatesTheAgentUntilReleased() throws Exception {
        long agentId = registerAgent();

        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content(event("EXPLOIT_ATTEMPT", "CRITICAL", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.action").value("BLOCKED"))
                .andExpect(jsonPath("$.agentStatus").value("ISOLATED"));

        mvc.perform(post("/api/agents/{id}/heartbeat", agentId))
                .andExpect(jsonPath("$.status").value("ISOLATED"));

        mvc.perform(post("/api/agents/{id}/release", agentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFFLINE"));

        mvc.perform(post("/api/agents/{id}/release", agentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFFLINE"));

        mvc.perform(post("/api/agents/{id}/heartbeat", agentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONLINE"));

        mvc.perform(post("/api/agents/{id}/release", agentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONLINE"));
    }

    @Test
    void aiToolUsageFollowsTheAllowList() throws Exception {
        long agentId = registerAgent();

        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content(event("AI_TOOL_USAGE", "LOW", "GitHub-Copilot")))
                .andExpect(jsonPath("$.action").value("ALERTED"));

        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content(event("AI_TOOL_USAGE", "LOW", "shadow-llm")))
                .andExpect(jsonPath("$.action").value("BLOCKED"));
    }

    @Test
    void aiToolUsageWithoutToolNameIsRejected() throws Exception {
        long agentId = registerAgent();

        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content(event("AI_TOOL_USAGE", "LOW", null)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidEventReturnsFieldErrors() throws Exception {
        long agentId = registerAgent();

        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type": "RANSOMWARE_ATTEMPT", "processName": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.severity").exists())
                .andExpect(jsonPath("$.errors.processName").exists());
    }

    @Test
    void unknownAgentReturns404() throws Exception {
        mvc.perform(post("/api/agents/{id}/events", 999_999).contentType(MediaType.APPLICATION_JSON)
                        .content(event("RANSOMWARE_ATTEMPT", "HIGH", null)))
                .andExpect(status().isNotFound());
    }

    @Test
    void policyUpdateIncrementsVersionSeenOnHeartbeat() throws Exception {
        String policyName = "strict-" + UUID.randomUUID();
        MvcResult created = mvc.perform(post("/api/policies").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "mode": "PREVENT", "blockUnsanctionedAiTools": true,
                                 "allowedAiTools": []}
                                """.formatted(policyName)))
                .andExpect(status().isCreated())
                .andReturn();
        long policyId = ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();

        long agentId = registerAgent();
        mvc.perform(put("/api/agents/{id}/policy", agentId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"policyId\": " + policyId + "}"))
                .andExpect(jsonPath("$.policyName").value(policyName));

        mvc.perform(put("/api/policies/{id}", policyId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "mode": "DETECT", "blockUnsanctionedAiTools": false,
                                 "allowedAiTools": ["cursor"]}
                                """.formatted(policyName)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        mvc.perform(post("/api/agents/{id}/heartbeat", agentId))
                .andExpect(jsonPath("$.policyId").value(policyId))
                .andExpect(jsonPath("$.policyVersion").value(1));
    }

    @Test
    void createdPolicyResponseCarriesTheStoredVersion() throws Exception {
        MvcResult created = mvc.perform(post("/api/policies").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "tools-%s", "mode": "PREVENT", "blockUnsanctionedAiTools": true,
                                 "allowedAiTools": ["cursor"]}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andReturn();
        String body = created.getResponse().getContentAsString();
        long policyId = ((Number) JsonPath.read(body, "$.id")).longValue();
        int createdVersion = JsonPath.read(body, "$.version");

        mvc.perform(get("/api/policies/{id}", policyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(createdVersion));
    }

    @Test
    void duplicatePolicyNameIsRejected() throws Exception {
        String body = """
                {"name": "dup-%s", "mode": "DETECT", "blockUnsanctionedAiTools": false}
                """.formatted(UUID.randomUUID());

        mvc.perform(post("/api/policies").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/policies").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void exposureSummaryCountsRecentEvents() throws Exception {
        long agentId = registerAgent();
        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                .content(event("RANSOMWARE_ATTEMPT", "HIGH", null)));

        mvc.perform(get("/api/dashboard/exposure").param("hours", "24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEvents").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.blockedEvents").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.eventsBySeverity.HIGH").value(greaterThanOrEqualTo(1)));
    }

    @Test
    void eventsCanBeFilteredByAgentAndSeverity() throws Exception {
        long agentId = registerAgent();
        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                .content(event("SUSPICIOUS_PROCESS", "MEDIUM", null)));
        mvc.perform(post("/api/agents/{id}/events", agentId).contentType(MediaType.APPLICATION_JSON)
                .content(event("RANSOMWARE_ATTEMPT", "HIGH", null)));

        mvc.perform(get("/api/events").param("agentId", String.valueOf(agentId)).param("severity", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("RANSOMWARE_ATTEMPT"));
    }
}
