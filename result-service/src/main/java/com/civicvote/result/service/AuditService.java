package com.civicvote.result.service;

import com.civicvote.result.dto.AuditResponse;
import com.civicvote.result.model.CastVote;
import com.civicvote.result.repository.CastVoteRepository;
import com.civicvote.result.util.HashUtil;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuditService {

    private final CastVoteRepository castVoteRepository;

    public AuditService(CastVoteRepository castVoteRepository) {
        this.castVoteRepository = castVoteRepository;
    }

    public AuditResponse audit(Long electionId) {
        List<CastVote> chain =
                castVoteRepository.findByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberAsc(electionId);
        long total = castVoteRepository.countByElectionId(electionId);
        long chained = chain.size();
        long legacy = total - chained;

        String expectedPrevious = HashUtil.GENESIS;
        long expectedSequence = 1;

        for (CastVote ballot : chain) {
            long sequence = ballot.getSequenceNumber();

            if (sequence != expectedSequence) {
                return broken(electionId, total, chained, legacy, sequence,
                        "A ballot is missing: expected sequence " + expectedSequence + " but found " + sequence);
            }
            if (!expectedPrevious.equals(ballot.getPreviousHash())) {
                return broken(electionId, total, chained, legacy, sequence,
                        "Chain link broken at ballot " + sequence);
            }
            String recomputed = HashUtil.computeHash(
                    ballot.getElectionId(), sequence, ballot.getCandidateId(), ballot.getPreviousHash());
            if (!recomputed.equals(ballot.getBallotHash())) {
                return broken(electionId, total, chained, legacy, sequence,
                        "Ballot " + sequence + " has been altered");
            }

            expectedPrevious = ballot.getBallotHash();
            expectedSequence++;
        }

        String message = chain.isEmpty()
                ? "No chained ballots yet for this election"
                : "Audit passed: all " + chained + " chained ballots are intact";
        String finalHash = chain.isEmpty() ? HashUtil.GENESIS : expectedPrevious;

        return new AuditResponse(electionId, total, chained, legacy, true, null, message, finalHash);
    }

    private AuditResponse broken(Long electionId, long total, long chained, long legacy,
                                 long sequence, String message) {
        return new AuditResponse(electionId, total, chained, legacy, false, sequence, message, null);
    }
}