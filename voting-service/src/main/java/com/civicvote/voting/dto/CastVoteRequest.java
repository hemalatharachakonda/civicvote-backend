package com.civicvote.voting.dto;

import lombok.Data;

@Data
public class CastVoteRequest {
    private Long electionId;
    private Long candidateId;
}
