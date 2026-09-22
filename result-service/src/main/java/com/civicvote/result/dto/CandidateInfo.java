package com.civicvote.result.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CandidateInfo {
    private Long candidateId;
    private String name;
    private String party;
}
