package com.civicvote.voting.client;

import com.civicvote.voting.dto.RecordVoteRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ResultClient {

    private final RestTemplate restTemplate;

    public ResultClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * The required Voting -> Result inter-service call from PS019.
     * Forwards the voter's own JWT (via Authorization header) so Result
     * Service's security filter accepts the request - Result Service never
     * learns WHO the voter is beyond what the token's subject contains,
     * and this endpoint never persists that email anywhere.
     */
    public void recordVote(Long electionId, Long candidateId, String bearerToken) {
        RecordVoteRequest request = new RecordVoteRequest();
        request.setElectionId(electionId);
        request.setCandidateId(candidateId);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", bearerToken);
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

        HttpEntity<RecordVoteRequest> entity = new HttpEntity<>(request, headers);

        String url = "http://RESULT-SERVICE/results/record";
        restTemplate.postForEntity(url, entity, Void.class);
    }
}
