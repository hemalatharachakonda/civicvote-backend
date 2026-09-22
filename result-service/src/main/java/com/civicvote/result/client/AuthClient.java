package com.civicvote.result.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Component
public class AuthClient {

    private final RestTemplate restTemplate;

    public AuthClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public long getEligibleVoterCount(String state, String organization, String city) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString("http://AUTH-SERVICE/auth/voters/count");
        if (state != null) {
            builder.queryParam("state", state);
        }
        if (organization != null) {
            builder.queryParam("organization", organization);
        }
        if (city != null) {
            builder.queryParam("city", city);
        }
        URI uri = builder.build().encode().toUri();
        Long count = restTemplate.getForObject(uri, Long.class);
        return count == null ? 0 : count;
    }
}