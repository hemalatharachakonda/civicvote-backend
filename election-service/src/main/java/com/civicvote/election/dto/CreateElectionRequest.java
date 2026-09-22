package com.civicvote.election.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CreateElectionRequest {
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String electionType; // "POLITICAL" or "ORGANIZATION"
    private String state;        // required for POLITICAL, and also required (with city) for ORGANIZATION
    private String organization; // required for ORGANIZATION
    private String city;         // required for ORGANIZATION (used together with organization + state)
    private List<CandidateRequest> candidates;
}