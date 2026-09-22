package com.civicvote.result.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ElectionResultResponse {
    private Long electionId;
    private String title;
    private String status;
    private long votesCast;
    private long eligibleVoters;
    private List<CandidateResultRow> candidates;
}