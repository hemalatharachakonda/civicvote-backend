package com.civicvote.result.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The anonymous ballot. No voter reference and no timestamp, so it cannot be
 * matched to a voter. Each ballot is linked to the previous one in its election
 * by a SHA-256 hash chain, so any later edit or deletion is detectable.
 */
@Entity
@Table(name = "cast_votes", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"election_id", "sequence_number"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CastVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "election_id")
    private Long electionId;

    @Column(name = "candidate_id")
    private Long candidateId;

    @Column(name = "sequence_number")
    private Long sequenceNumber;

    @Column(name = "previous_hash", length = 64)
    private String previousHash;

    @Column(name = "ballot_hash", length = 64)
    private String ballotHash;
}