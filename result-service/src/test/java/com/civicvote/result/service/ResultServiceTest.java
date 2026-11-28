package com.civicvote.result.service;

import com.civicvote.result.client.AuthClient;
import com.civicvote.result.client.ElectionClient;
import com.civicvote.result.dto.RecordVoteRequest;
import com.civicvote.result.model.CastVote;
import com.civicvote.result.repository.CastVoteRepository;
import com.civicvote.result.util.HashUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ResultServiceTest {

    @Mock
    private CastVoteRepository castVoteRepository;
    @Mock
    private ElectionClient electionClient;
    @Mock
    private AuthClient authClient;

    @InjectMocks
    private ResultService resultService;

    private RecordVoteRequest ballot(long electionId, long candidateId) {
        RecordVoteRequest r = new RecordVoteRequest();
        r.setElectionId(electionId);
        r.setCandidateId(candidateId);
        return r;
    }

    @Test
    void firstBallotStartsTheChainAtGenesis() {
        when(castVoteRepository.findTopByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberDesc(anyLong()))
                .thenReturn(Optional.empty());

        resultService.recordVote(ballot(5L, 20L));

        ArgumentCaptor<CastVote> captor = ArgumentCaptor.forClass(CastVote.class);
        verify(castVoteRepository).saveAndFlush(captor.capture());
        CastVote saved = captor.getValue();

        assertEquals(1L, saved.getSequenceNumber());
        assertEquals(HashUtil.GENESIS, saved.getPreviousHash());
        assertEquals(HashUtil.computeHash(5L, 1L, 20L, HashUtil.GENESIS), saved.getBallotHash());
    }

    @Test
    void nextBallotLinksToThePreviousHash() {
        CastVote previous = new CastVote();
        previous.setSequenceNumber(1L);
        previous.setBallotHash("previous-hash");
        when(castVoteRepository.findTopByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberDesc(anyLong()))
                .thenReturn(Optional.of(previous));

        resultService.recordVote(ballot(5L, 21L));

        ArgumentCaptor<CastVote> captor = ArgumentCaptor.forClass(CastVote.class);
        verify(castVoteRepository).saveAndFlush(captor.capture());
        CastVote saved = captor.getValue();

        assertEquals(2L, saved.getSequenceNumber());
        assertEquals("previous-hash", saved.getPreviousHash());
        assertEquals(HashUtil.computeHash(5L, 2L, 21L, "previous-hash"), saved.getBallotHash());
    }

    @Test
    void retriesWhenTwoVotesCollideOnTheSameSequence() {
        when(castVoteRepository.findTopByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberDesc(anyLong()))
                .thenReturn(Optional.empty());
        when(castVoteRepository.saveAndFlush(any(CastVote.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate sequence"))
                .thenAnswer(inv -> inv.getArgument(0));

        resultService.recordVote(ballot(5L, 20L));

        verify(castVoteRepository, times(2)).saveAndFlush(any(CastVote.class));
    }
}