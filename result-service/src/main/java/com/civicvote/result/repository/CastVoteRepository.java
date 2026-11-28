package com.civicvote.result.repository;

import com.civicvote.result.model.CastVote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CastVoteRepository extends JpaRepository<CastVote, Long> {

    List<CastVote> findAllByElectionId(Long electionId);

    long countByElectionIdAndCandidateId(Long electionId, Long candidateId);

    long countByElectionId(Long electionId);

    Optional<CastVote> findTopByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberDesc(Long electionId);

    List<CastVote> findByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberAsc(Long electionId);
}