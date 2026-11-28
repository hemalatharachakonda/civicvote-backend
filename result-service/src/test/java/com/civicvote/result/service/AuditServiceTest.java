package com.civicvote.result.service;

import com.civicvote.result.dto.AuditResponse;
import com.civicvote.result.model.CastVote;
import com.civicvote.result.repository.CastVoteRepository;
import com.civicvote.result.util.HashUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuditServiceTest {

    private static final Long ELECTION_ID = 5L;

    private CastVoteRepository repository;
    private AuditService auditService;

    @BeforeEach
    void setUp() {
        repository = mock(CastVoteRepository.class);
        auditService = new AuditService(repository);
    }

    private CastVote ballot(long sequence, long candidateId, String previousHash) {
        CastVote v = new CastVote();
        v.setElectionId(ELECTION_ID);
        v.setSequenceNumber(sequence);
        v.setCandidateId(candidateId);
        v.setPreviousHash(previousHash);
        v.setBallotHash(HashUtil.computeHash(ELECTION_ID, sequence, candidateId, previousHash));
        return v;
    }

    private List<CastVote> validChain() {
        CastVote b1 = ballot(1, 20, HashUtil.GENESIS);
        CastVote b2 = ballot(2, 21, b1.getBallotHash());
        CastVote b3 = ballot(3, 20, b2.getBallotHash());
        return new ArrayList<>(List.of(b1, b2, b3));
    }

    private void givenChain(List<CastVote> chain) {
        when(repository.findByElectionIdAndBallotHashIsNotNullOrderBySequenceNumberAsc(ELECTION_ID))
                .thenReturn(chain);
        when(repository.countByElectionId(ELECTION_ID)).thenReturn((long) chain.size());
    }

    @Test
    void intactChainPassesTheAudit() {
        givenChain(validChain());

        AuditResponse result = auditService.audit(ELECTION_ID);

        assertTrue(result.isValid());
        assertEquals(3L, result.getChainedBallots());
    }

    @Test
    void emptyElectionPassesTheAudit() {
        givenChain(new ArrayList<>());

        assertTrue(auditService.audit(ELECTION_ID).isValid());
    }

    @Test
    void alteredBallotIsDetected() {
        List<CastVote> chain = validChain();
        chain.get(1).setCandidateId(99L);
        givenChain(chain);

        AuditResponse result = auditService.audit(ELECTION_ID);

        assertFalse(result.isValid());
        assertEquals(2L, result.getFirstBrokenSequence());
    }

    @Test
    void deletedBallotInTheMiddleIsDetected() {
        List<CastVote> chain = validChain();
        chain.remove(1);
        givenChain(chain);

        AuditResponse result = auditService.audit(ELECTION_ID);

        assertFalse(result.isValid());
        assertEquals(3L, result.getFirstBrokenSequence());
    }
}