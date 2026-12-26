package com.guyrotshild.endpointguard.agent;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.guyrotshild.endpointguard.agent.AgentDtos.AgentResponse;
import com.guyrotshild.endpointguard.agent.AgentDtos.AssignPolicyRequest;
import com.guyrotshild.endpointguard.agent.AgentDtos.HeartbeatResponse;
import com.guyrotshild.endpointguard.agent.AgentDtos.RegisterAgentRequest;
import com.guyrotshild.endpointguard.agent.AgentDtos.RegistrationResult;
import com.guyrotshild.endpointguard.policy.PolicyDtos.PolicyResponse;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    /** 201 for a new agent, 200 when an existing agent re-registers. */
    @PostMapping
    public ResponseEntity<AgentResponse> register(@Valid @RequestBody RegisterAgentRequest request) {
        RegistrationResult result = agentService.register(request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.agent());
    }

    @GetMapping
    public List<AgentResponse> list(@RequestParam(required = false) AgentStatus status) {
        return agentService.list(status);
    }

    @GetMapping("/{id}")
    public AgentResponse get(@PathVariable Long id) {
        return agentService.get(id);
    }

    @PostMapping("/{id}/heartbeat")
    public HeartbeatResponse heartbeat(@PathVariable Long id) {
        return agentService.heartbeat(id);
    }

    /** The policy the agent should enforce. Agents call this when the heartbeat reports a newer version. */
    @GetMapping("/{id}/policy")
    public PolicyResponse policy(@PathVariable Long id) {
        return agentService.policyFor(id);
    }

    @PutMapping("/{id}/policy")
    public AgentResponse assignPolicy(@PathVariable Long id, @Valid @RequestBody AssignPolicyRequest request) {
        return agentService.assignPolicy(id, request.policyId());
    }

    @PostMapping("/{id}/release")
    public AgentResponse release(@PathVariable Long id) {
        return agentService.release(id);
    }
}
