package com.civicvote.result.service;

import com.civicvote.result.client.AuthClient;
import com.civicvote.result.client.ElectionClient;
import com.civicvote.result.dto.*;
import com.civicvote.result.model.CastVote;
import com.civicvote.result.repository.CastVoteRepository;
import com.civicvote.result.util.HashUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ResultService {

    private static final int MAX_CHAIN_ATTEMPTS = 5;

    private final CastVoteRepository castVoteRepository;
    private final ElectionClient electionClient;
    private final AuthClient authClient;

    public ResultService(CastVoteRepository castVoteRepository, ElectionClient electionClient, AuthClient authClient) {
        this.castVoteRepository = castVoteRepository;
        this.electionClient = electionClient;
        this.authClient = authClient;
    }

    /**
     * Appends an anonymous ballot to the election's hash chain. If two votes
     * arrive at the same moment, the unique (election, sequence) constraint
     * rejects the second one and we retry with the new chain tip.
     */
    public void recordVote(RecordVoteRequest request) {
        for (int attempt = 1; attempt <= MAX_CHAIN_ATTEMPTS; attempt++) {
            Optional<CastVote> last = castVoteRepository
                    .findTopByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberDesc(request.getElectionId());

            long sequence = last.map(v -> v.getSequenceNumber() + 1).orElse(1L);
            String previousHash = last.map(CastVote::getBallotHash).orElse(HashUtil.GENESIS);

            CastVote vote = new CastVote();
            vote.setElectionId(request.getElectionId());
            vote.setCandidateId(request.getCandidateId());
            vote.setSequenceNumber(sequence);
            vote.setPreviousHash(previousHash);
            vote.setBallotHash(HashUtil.computeHash(
                    request.getElectionId(), sequence, request.getCandidateId(), previousHash));

            try {
                castVoteRepository.saveAndFlush(vote);
                return;
            } catch (DataIntegrityViolationException e) {
                if (attempt == MAX_CHAIN_ATTEMPTS) {
                    throw new RuntimeException("Could not record the ballot, please try again");
                }
            }
        }
    }

    public ElectionResultResponse getResults(Long electionId) {
        ElectionInfo election = electionClient.getElection(electionId);
        if (election == null) {
            throw new RuntimeException("Election not found");
        }

        List<CandidateResultRow> rows = election.getCandidates() == null
                ? List.of()
                : election.getCandidates().stream()
                    .map(c -> new CandidateResultRow(
                            c.getCandidateId(),
                            c.getName(),
                            c.getParty(),
                            castVoteRepository.countByElectionIdAndCandidateId(electionId, c.getCandidateId())
                    ))
                    .collect(Collectors.toList());

        long votesCast = castVoteRepository.countByElectionId(electionId);

        long eligibleVoters = "POLITICAL".equals(election.getElectionType())
                ? authClient.getEligibleVoterCount(election.getState(), null, null)
                : authClient.getEligibleVoterCount(election.getState(), election.getOrganization(), election.getCity());

        return new ElectionResultResponse(
                election.getElectionId(),
                election.getTitle(),
                election.getStatus(),
                votesCast,
                eligibleVoters,
                rows
        );
    }

    public String exportResultsCsv(Long electionId) {
        ElectionResultResponse results = getResults(electionId);

        StringBuilder csv = new StringBuilder();
        csv.append("Election: ").append(results.getTitle()).append("\n");
        csv.append("Status: ").append(results.getStatus()).append("\n");
        csv.append("Votes Cast: ").append(results.getVotesCast()).append("\n");
        csv.append("Eligible Voters: ").append(results.getEligibleVoters()).append("\n\n");
        csv.append("Candidate,Party,Votes\n");

        for (CandidateResultRow row : results.getCandidates()) {
            csv.append(escapeCsv(row.getName())).append(",")
               .append(escapeCsv(row.getParty())).append(",")
               .append(row.getVoteCount()).append("\n");
        }
        return csv.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}