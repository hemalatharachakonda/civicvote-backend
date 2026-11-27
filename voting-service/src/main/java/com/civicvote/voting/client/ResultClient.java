package com.civicvote.voting.client;

import com.civicvote.voting.dto.RecordVoteRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ResultClient {

    private final RestTemplate restTemplate;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public ResultClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * The required Voting -> Result inter-service call from PS019.
     * Sends the voter's JWT plus a secret internal key. Result Service rejects
     * /results/record calls that don't carry the key, so voters cannot post
     * ballots directly through the gateway.
     */
    public void recordVote(Long electionId, Long candidateId, String bearerToken) {
        RecordVoteRequest request = new RecordVoteRequest();
        request.setElectionId(electionId);
        request.setCandidateId(candidateId);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", bearerToken);
        headers.set("X-Internal-Key", internalApiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<RecordVoteRequest> entity = new HttpEntity<>(request, headers);

        String url = "http://RESULT-SERVICE/results/record";
        restTemplate.postForEntity(url, entity, Void.class);
    }
}