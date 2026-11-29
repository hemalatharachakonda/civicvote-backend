package com.civicvote.voting.service;

import com.civicvote.voting.client.AuthClient;
import com.civicvote.voting.client.ElectionClient;
import com.civicvote.voting.client.ResultClient;
import com.civicvote.voting.dto.CastVoteRequest;
import com.civicvote.voting.dto.ElectionInfo;
import com.civicvote.voting.dto.VoteConfirmation;
import com.civicvote.voting.dto.VoterProfile;
import com.civicvote.voting.exception.ResultServiceUnavailableException;
import com.civicvote.voting.model.VoteRecord;
import com.civicvote.voting.repository.VoteRecordRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class VotingService {

    private final VoteRecordRepository voteRecordRepository;
    private final ElectionClient electionClient;
    private final ResultClient resultClient;
    private final AuthClient authClient;

    public VotingService(VoteRecordRepository voteRecordRepository,
                          ElectionClient electionClient,
                          ResultClient resultClient,
                          AuthClient authClient) {
        this.voteRecordRepository = voteRecordRepository;
        this.electionClient = electionClient;
        this.resultClient = resultClient;
        this.authClient = authClient;
    }

    public VoteConfirmation castVote(CastVoteRequest request, String voterEmail, String bearerToken) {

        // Rule 1: one vote per user per election
        if (voteRecordRepository.existsByVoterEmailAndElectionId(voterEmail, request.getElectionId())) {
            throw new RuntimeException("You have already voted in this election");
        }

        // Rule 2: election must exist and be ACTIVE
        ElectionInfo election = electionClient.getElection(request.getElectionId());
        if (election == null) {
            throw new RuntimeException("Election not found");
        }
        if (!"ACTIVE".equals(election.getStatus())) {
            throw new RuntimeException("This election is not currently open for voting");
        }

        // Rule 3: candidate must actually belong to this election
        boolean validCandidate = election.getCandidates() != null && election.getCandidates().stream()
                .anyMatch(c -> c.getCandidateId().equals(request.getCandidateId()));
        if (!validCandidate) {
            throw new RuntimeException("Invalid candidate for this election");
        }

        // Rule 4: the voter's LIVE account state, read from the Auth Service on every vote
        // (the token alone is not enough: it can be up to 24 hours old)
        VoterProfile voter = authClient.getMyProfile(bearerToken);
        if (voter == null) {
            throw new RuntimeException("Unable to verify voter eligibility");
        }
        if (!Boolean.TRUE.equals(voter.getActive())) {
            throw new RuntimeException("Your account has been deactivated");
        }
        if (!Boolean.FALSE.equals(voter.getMustChangePassword())) {
            throw new RuntimeException("Please set your own password before voting");
        }

        // Rule 5: voter eligibility - POLITICAL matches on state only;
        // ORGANIZATION matches on organization + city + state together
        if ("POLITICAL".equals(election.getElectionType())) {
            if (!Objects.equals(voter.getState(), election.getState())) {
                throw new RuntimeException("You are not eligible to vote in this election - state does not match");
            }
        } else if ("ORGANIZATION".equals(election.getElectionType())) {
            boolean orgMatches = Objects.equals(voter.getOrganization(), election.getOrganization());
            boolean cityMatches = Objects.equals(voter.getCity(), election.getCity());
            boolean stateMatches = Objects.equals(voter.getState(), election.getState());
            if (!orgMatches || !cityMatches || !stateMatches) {
                throw new RuntimeException("You are not eligible to vote in this election - organization, city, and state must all match");
            }
        }

        // Record ONLY that this voter voted - never which candidate
        VoteRecord record = new VoteRecord();
        record.setVoterEmail(voterEmail);
        record.setElectionId(request.getElectionId());
        record.setVotedAt(LocalDateTime.now());
        voteRecordRepository.save(record);

        // Send the ballot (electionId + candidateId, no voter identity) to Result Service.
        // If that fails, undo the "has voted" record so the voter is not locked out
        // of an election whose ballot was never counted.
        try {
            resultClient.recordVote(request.getElectionId(), request.getCandidateId(), bearerToken);
        } catch (Exception e) {
            voteRecordRepository.delete(record);
            throw new ResultServiceUnavailableException(
                    "Your vote could not be recorded right now. Please try again in a moment.");
        }

        return new VoteConfirmation("Vote cast successfully", request.getElectionId(), record.getVotedAt());
    }
}
