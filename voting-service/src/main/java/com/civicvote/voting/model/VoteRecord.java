package com.civicvote.voting.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

/**
 * Tracks that a voter has voted in an election - enforces one-vote-per-user.
 * Deliberately does NOT store which candidate they chose - that lives
 * separately and anonymously in Result Service's CastVote table.
 */
@Entity
@Table(name = "vote_records", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"voterEmail", "electionId"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoteRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String voterEmail;
    private Long electionId;
    private LocalDateTime votedAt;
}
