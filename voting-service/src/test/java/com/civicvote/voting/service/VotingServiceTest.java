package com.civicvote.voting.service;

import com.civicvote.voting.client.AuthClient;
import com.civicvote.voting.client.ElectionClient;
import com.civicvote.voting.client.ResultClient;
import com.civicvote.voting.dto.CandidateInfo;
import com.civicvote.voting.dto.CastVoteRequest;
import com.civicvote.voting.dto.ElectionInfo;
import com.civicvote.voting.dto.VoteConfirmation;
import com.civicvote.voting.dto.VoterProfile;
import com.civicvote.voting.exception.ResultServiceUnavailableException;
import com.civicvote.voting.model.VoteRecord;
import com.civicvote.voting.repository.VoteRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VotingServiceTest {

    private static final String EMAIL = "voter@civicvote.com";
    private static final String TOKEN = "Bearer test-token";

    @Mock
    private VoteRecordRepository voteRecordRepository;
    @Mock
    private ElectionClient electionClient;
    @Mock
    private ResultClient resultClient;
    @Mock
    private AuthClient authClient;

    @InjectMocks
    private VotingService votingService;

    private CastVoteRequest request(long electionId, long candidateId) {
        CastVoteRequest r = new CastVoteRequest();
        r.setElectionId(electionId);
        r.setCandidateId(candidateId);
        return r;
    }

    private ElectionInfo activeOrganizationElection() {
        ElectionInfo e = new ElectionInfo();
        e.setElectionId(1L);
        e.setStatus("ACTIVE");
        e.setElectionType("ORGANIZATION");
        e.setState("Tamil Nadu");
        e.setOrganization("CivicVote Org");
        e.setCity("Chennai");
        e.setCandidates(List.of(
                new CandidateInfo(10L, "Alice", "Party A"),
                new CandidateInfo(11L, "Bob", "Party B")));
        return e;
    }

    /** An activated, active voter whose details match the election. */
    private VoterProfile eligibleVoter() {
        VoterProfile v = new VoterProfile();
        v.setEmail(EMAIL);
        v.setState("Tamil Nadu");
        v.setOrganization("CivicVote Org");
        v.setCity("Chennai");
        v.setActive(true);
        v.setMustChangePassword(false);
        return v;
    }

    @Test
    void rejectsSecondVoteInSameElection() {
        when(voteRecordRepository.existsByVoterEmailAndElectionId(EMAIL, 1L)).thenReturn(true);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        assertTrue(ex.getMessage().contains("already voted"));
        verify(voteRecordRepository, never()).save(any(VoteRecord.class));
    }

    @Test
    void rejectsVoteWhenElectionIsNotActive() {
        ElectionInfo closed = activeOrganizationElection();
        closed.setStatus("CLOSED");
        when(electionClient.getElection(1L)).thenReturn(closed);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        assertTrue(ex.getMessage().contains("not currently open"));
        verify(resultClient, never()).recordVote(anyLong(), anyLong(), anyString());
    }

    @Test
    void rejectsCandidateFromAnotherElection() {
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 999L), EMAIL, TOKEN));

        assertTrue(ex.getMessage().contains("Invalid candidate"));
    }

    @Test
    void rejectsIneligibleVoter() {
        VoterProfile otherCity = eligibleVoter();
        otherCity.setCity("Madurai");
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());
        when(authClient.getMyProfile(TOKEN)).thenReturn(otherCity);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        assertTrue(ex.getMessage().contains("not eligible"));
        verify(voteRecordRepository, never()).save(any(VoteRecord.class));
    }

    @Test
    void rejectsVoterWhoHasNotSetTheirOwnPassword() {
        VoterProfile notActivated = eligibleVoter();
        notActivated.setMustChangePassword(true);
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());
        when(authClient.getMyProfile(TOKEN)).thenReturn(notActivated);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        assertTrue(ex.getMessage().contains("set your own password"));
        verify(voteRecordRepository, never()).save(any(VoteRecord.class));
        verify(resultClient, never()).recordVote(anyLong(), anyLong(), anyString());
    }

    @Test
    void rejectsDeactivatedVoterEvenWithAValidToken() {
        VoterProfile deactivated = eligibleVoter();
        deactivated.setActive(false);
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());
        when(authClient.getMyProfile(TOKEN)).thenReturn(deactivated);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        assertTrue(ex.getMessage().contains("deactivated"));
        verify(voteRecordRepository, never()).save(any(VoteRecord.class));
    }

    @Test
    void rejectsVoteWhenAccountStateIsMissingFromTheProfile() {
        VoterProfile unknownState = eligibleVoter();
        unknownState.setActive(null);
        unknownState.setMustChangePassword(null);
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());
        when(authClient.getMyProfile(TOKEN)).thenReturn(unknownState);

        assertThrows(RuntimeException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        verify(voteRecordRepository, never()).save(any(VoteRecord.class));
    }

    @Test
    void validVoteIsRecordedAndSentToResultService() {
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());
        when(authClient.getMyProfile(TOKEN)).thenReturn(eligibleVoter());
        when(voteRecordRepository.save(any(VoteRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        VoteConfirmation confirmation = votingService.castVote(request(1L, 10L), EMAIL, TOKEN);

        assertEquals("Vote cast successfully", confirmation.getMessage());
        verify(voteRecordRepository).save(any(VoteRecord.class));
        verify(resultClient).recordVote(1L, 10L, TOKEN);
    }

    @Test
    void voteRecordIsRemovedWhenResultServiceFails() {
        when(electionClient.getElection(1L)).thenReturn(activeOrganizationElection());
        when(authClient.getMyProfile(TOKEN)).thenReturn(eligibleVoter());
        when(voteRecordRepository.save(any(VoteRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("Result service down"))
                .when(resultClient).recordVote(anyLong(), anyLong(), anyString());

        assertThrows(ResultServiceUnavailableException.class,
                () -> votingService.castVote(request(1L, 10L), EMAIL, TOKEN));

        verify(voteRecordRepository).delete(any(VoteRecord.class));
    }
}
