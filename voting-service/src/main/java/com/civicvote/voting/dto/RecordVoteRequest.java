package com.civicvote.voting.dto;

import lombok.Data;

@Data
public class RecordVoteRequest {
    private Long electionId;
    private Long candidateId;
}
