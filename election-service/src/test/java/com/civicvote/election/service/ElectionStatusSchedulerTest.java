package com.civicvote.election.service;

import com.civicvote.election.model.Election;
import com.civicvote.election.repository.ElectionRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ElectionStatusSchedulerTest {

    @Test
    void upcomingElectionBecomesActiveAtItsStartTime() {
        ElectionRepository repository = mock(ElectionRepository.class);
        ElectionStatusScheduler scheduler = new ElectionStatusScheduler(repository);

        Election election = new Election();
        election.setStatus(Election.ElectionStatus.UPCOMING);
        election.setStartTime(LocalDateTime.now().minusMinutes(1));
        election.setEndTime(LocalDateTime.now().plusHours(1));

        when(repository.findByStatusAndStartTimeLessThanEqual(
                eq(Election.ElectionStatus.UPCOMING), any(LocalDateTime.class)))
                .thenReturn(List.of(election));

        scheduler.syncStatuses();

        assertEquals(Election.ElectionStatus.ACTIVE, election.getStatus());
    }

    @Test
    void electionPastItsEndTimeBecomesClosed() {
        ElectionRepository repository = mock(ElectionRepository.class);
        ElectionStatusScheduler scheduler = new ElectionStatusScheduler(repository);

        Election election = new Election();
        election.setStatus(Election.ElectionStatus.ACTIVE);
        election.setStartTime(LocalDateTime.now().minusHours(2));
        election.setEndTime(LocalDateTime.now().minusMinutes(1));

        when(repository.findByStatusNotAndEndTimeLessThanEqual(
                eq(Election.ElectionStatus.CLOSED), any(LocalDateTime.class)))
                .thenReturn(List.of(election));

        scheduler.syncStatuses();

        assertEquals(Election.ElectionStatus.CLOSED, election.getStatus());
    }
}