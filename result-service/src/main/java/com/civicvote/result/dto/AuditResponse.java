package com.civicvote.result.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuditResponse {
    private Long electionId;
    private long totalBallots;
    private long chainedBallots;
    private long legacyUnchainedBallots;
    private boolean valid;
    private Long firstBrokenSequence;
    private String message;
    private String finalHash;
}