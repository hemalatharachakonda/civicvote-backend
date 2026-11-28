package com.civicvote.result.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.util.Map;

@RestController
@RequestMapping("/results")
public class InstanceController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${server.port:8084}")
    private String port;

    // Public: shows which running instance answered (used for the load-balancing demo)
    @GetMapping("/instance")
    public Map<String, String> instance() {
        String host;
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            host = "unknown";
        }
        return Map.of("service", applicationName, "host", host, "port", port);
    }
}