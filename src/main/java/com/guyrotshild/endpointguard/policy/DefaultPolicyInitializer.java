package com.guyrotshild.endpointguard.policy;

import java.time.Clock;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Makes sure a default policy exists, so newly registered agents are always protected. */
@Component
public class DefaultPolicyInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultPolicyInitializer.class);

    private final PolicyRepository policies;
    private final Clock clock;

    public DefaultPolicyInitializer(PolicyRepository policies, Clock clock) {
        this.policies = policies;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (policies.existsByName(PolicyService.DEFAULT_POLICY_NAME)) {
            return;
        }
        policies.save(new Policy(PolicyService.DEFAULT_POLICY_NAME, PreventionMode.PREVENT, true,
                Set.of("github-copilot", "chatgpt-enterprise"), clock.instant()));
        log.info("Created default policy");
    }
}
