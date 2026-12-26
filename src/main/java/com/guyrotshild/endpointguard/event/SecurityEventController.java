package com.guyrotshild.endpointguard.event;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.guyrotshild.endpointguard.common.PageResponse;
import com.guyrotshild.endpointguard.event.EventDtos.EventDecisionResponse;
import com.guyrotshild.endpointguard.event.EventDtos.ReportEventRequest;
import com.guyrotshild.endpointguard.event.EventDtos.SecurityEventResponse;

@RestController
public class SecurityEventController {

    private final SecurityEventService eventService;

    public SecurityEventController(SecurityEventService eventService) {
        this.eventService = eventService;
    }

    /** Called by agents. The response tells the agent whether to block the activity. */
    @PostMapping("/api/agents/{agentId}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventDecisionResponse report(@PathVariable Long agentId, @Valid @RequestBody ReportEventRequest request) {
        return eventService.report(agentId, request);
    }

    @GetMapping("/api/events")
    public PageResponse<SecurityEventResponse> search(@RequestParam(required = false) Long agentId,
                                                      @RequestParam(required = false) Severity severity,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return eventService.search(agentId, severity, page, size);
    }
}
