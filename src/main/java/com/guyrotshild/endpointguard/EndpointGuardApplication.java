package com.guyrotshild.endpointguard;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EndpointGuardApplication {

    public static void main(String[] args) {
        SpringApplication.run(EndpointGuardApplication.class, args);
    }

    /** A single clock for the whole app, so time-based logic can be controlled in tests. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
