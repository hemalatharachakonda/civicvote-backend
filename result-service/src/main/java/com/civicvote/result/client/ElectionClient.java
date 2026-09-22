package com.civicvote.result.client;

import com.civicvote.result.dto.ElectionInfo;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ElectionClient {

    private final RestTemplate restTemplate;

    public ElectionClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ElectionInfo getElection(Long electionId) {
        String url = "http://ELECTION-SERVICE/elections/" + electionId;
        return restTemplate.getForObject(url, ElectionInfo.class);
    }
}
