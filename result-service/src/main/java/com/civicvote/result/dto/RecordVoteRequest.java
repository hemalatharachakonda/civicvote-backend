package com.civicvote.result.dto;

import lombok.Data;

@Data
public class RecordVoteRequest {
    private Long electionId;
    private Long candidateId;
}
