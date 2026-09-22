package com.civicvote.result.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CandidateResultRow {
    private Long candidateId;
    private String name;
    private String party;
    private long voteCount;
}
