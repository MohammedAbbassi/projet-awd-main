package com.tijara360.analytics.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

/**
 * Declarative OpenFeign client for synchronous, real-time queries against the
 * Startup Builder Service (SOP-104). The target is resolved dynamically through
 * Eureka by logical service name — no hardcoded host or port.
 */
@FeignClient(name = "${analytics.clients.startup-service:startup-builder-service}", path = "/api")
public interface StartupClient {

    @GetMapping("/projects")
    List<Map<String, Object>> listProjects();

    @GetMapping("/projects/{projectId}")
    Map<String, Object> getProject(@PathVariable("projectId") Long projectId);
}
