package com.civicvote.voting.repository;

import com.civicvote.voting.model.VoteRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoteRecordRepository extends JpaRepository<VoteRecord, Long> {
    boolean existsByVoterEmailAndElectionId(String voterEmail, Long electionId);
}
