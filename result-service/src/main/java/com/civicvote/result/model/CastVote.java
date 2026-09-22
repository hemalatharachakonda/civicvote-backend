package com.civicvote.result.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

/**
 * This is the actual anonymous ballot. It has NO reference to any voter
 * anywhere in this table or this service - only which election and which
 * candidate received a vote, and when. This is what makes the vote
 * anonymous: Voting Service knows WHO voted (but not for whom), and
 * Result Service knows WHAT was voted for (but not by whom). Neither
 * service alone can connect a voter to their choice.
 */
@Entity
@Table(name = "cast_votes")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CastVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long electionId;
    private Long candidateId;
    private LocalDateTime castAt;
}
