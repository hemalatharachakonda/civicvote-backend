package com.civicvote.voting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VoteConfirmation {
    private String message;
    private Long electionId;
    private LocalDateTime votedAt;
}
