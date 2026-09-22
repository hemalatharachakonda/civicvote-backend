package com.civicvote.voting.client;

import com.civicvote.voting.dto.ElectionInfo;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ElectionClient {

    private final RestTemplate restTemplate;

    public ElectionClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ElectionInfo getElection(Long electionId) {
        // ELECTION-SERVICE is resolved via Eureka by the @LoadBalanced RestTemplate.
        // Election Service's GET /elections/{id} is publicly permitted, so no
        // Authorization header needs to be forwarded for this particular call.
        String url = "http://ELECTION-SERVICE/elections/" + electionId;
        return restTemplate.getForObject(url, ElectionInfo.class);
    }
}
