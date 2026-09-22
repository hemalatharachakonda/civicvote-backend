package com.civicvote.election.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ElectionResponse {
    private Long electionId;
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String createdByEmail;
    private String electionType;
    private String state;
    private String organization;
    private String city;
    private List<CandidateResponse> candidates;
    private boolean locked;
}