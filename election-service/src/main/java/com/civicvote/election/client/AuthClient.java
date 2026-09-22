package com.civicvote.election.client;

import com.civicvote.election.dto.VoterProfile;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class AuthClient {

    private final RestTemplate restTemplate;

    public AuthClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public VoterProfile getMyProfile(String bearerToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", bearerToken);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        String url = "http://AUTH-SERVICE/auth/me";
        return restTemplate.exchange(url, HttpMethod.GET, entity, VoterProfile.class).getBody();
    }

    public long getVoterCount(String bearerToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", bearerToken);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        String url = "http://AUTH-SERVICE/auth/admin/voters/count";
        Long count = restTemplate.exchange(url, HttpMethod.GET, entity, Long.class).getBody();
        return count == null ? 0 : count;
    }
}
