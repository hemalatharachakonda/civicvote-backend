package com.civicvote.result.service;

import com.civicvote.result.client.AuthClient;
import com.civicvote.result.client.ElectionClient;
import com.civicvote.result.dto.*;
import com.civicvote.result.model.CastVote;
import com.civicvote.result.repository.CastVoteRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ResultService {

    private final CastVoteRepository castVoteRepository;
    private final ElectionClient electionClient;
    private final AuthClient authClient;

    public ResultService(CastVoteRepository castVoteRepository, ElectionClient electionClient, AuthClient authClient) {
        this.castVoteRepository = castVoteRepository;
        this.electionClient = electionClient;
        this.authClient = authClient;
    }

    public void recordVote(RecordVoteRequest request) {
        CastVote vote = new CastVote();
        vote.setElectionId(request.getElectionId());
        vote.setCandidateId(request.getCandidateId());
        vote.setCastAt(LocalDateTime.now());
        castVoteRepository.save(vote);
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