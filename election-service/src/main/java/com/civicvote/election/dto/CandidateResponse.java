package com.civicvote.election.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CandidateResponse {
    private Long candidateId;
    private String name;
    private String party;
    private String photoUrl;
}
