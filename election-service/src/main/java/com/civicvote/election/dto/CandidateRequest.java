package com.civicvote.election.dto;

import lombok.Data;

@Data
public class CandidateRequest {
    private String name;
    private String party;
}
