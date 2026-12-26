package com.guyrotshild.endpointguard.policy;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guyrotshild.endpointguard.common.ConflictException;
import com.guyrotshild.endpointguard.common.InvalidRequestException;
import com.guyrotshild.endpointguard.common.NotFoundException;
import com.guyrotshild.endpointguard.policy.PolicyDtos.PolicyRequest;
import com.guyrotshild.endpointguard.policy.PolicyDtos.PolicyResponse;

@Service
public class PolicyService {

    public static final String DEFAULT_POLICY_NAME = "default";

    private final PolicyRepository policies;
    private final Clock clock;

    public PolicyService(PolicyRepository policies, Clock clock) {
        this.policies = policies;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PolicyResponse> list() {
        return policies.findAll().stream().map(PolicyResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PolicyResponse get(Long id) {
        return PolicyResponse.from(findPolicy(id));
    }

    @Transactional
    public PolicyResponse create(PolicyRequest request) {
        if (policies.existsByName(request.name())) {
            throw new ConflictException("A policy named '" + request.name() + "' already exists");
        }
        Policy policy = new Policy(request.name(), request.mode(), request.blockUnsanctionedAiTools(),
                request.allowedAiTools(), clock.instant());
        // flush so the response carries the stored version (saving the allowed tools increments it)
        return PolicyResponse.from(policies.saveAndFlush(policy));
    }

    @Transactional
    public PolicyResponse update(Long id, PolicyRequest request) {
        Policy policy = findPolicy(id);
        boolean renamed = !policy.getName().equals(request.name());
        if (renamed && DEFAULT_POLICY_NAME.equals(policy.getName())) {
            throw new InvalidRequestException("The default policy cannot be renamed");
        }
        if (renamed && policies.existsByName(request.name())) {
            throw new ConflictException("A policy named '" + request.name() + "' already exists");
        }
        policy.update(request.name(), request.mode(), request.blockUnsanctionedAiTools(),
                request.allowedAiTools(), clock.instant());
        // flush so the response carries the incremented version
        return PolicyResponse.from(policies.saveAndFlush(policy));
    }

    @Transactional(readOnly = true)
    public Policy findPolicy(Long id) {
        return policies.findById(id).orElseThrow(() -> NotFoundException.of("Policy", id));
    }

    @Transactional(readOnly = true)
    public Policy defaultPolicy() {
        return policies.findByName(DEFAULT_POLICY_NAME)
                .orElseThrow(() -> new IllegalStateException("Default policy is missing"));
    }
}
