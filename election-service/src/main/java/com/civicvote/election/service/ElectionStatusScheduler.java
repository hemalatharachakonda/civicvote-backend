package com.civicvote.election.service;

import com.civicvote.election.model.Election;
import com.civicvote.election.repository.ElectionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class ElectionStatusScheduler {

    private final ElectionRepository electionRepository;

    public ElectionStatusScheduler(ElectionRepository electionRepository) {
        this.electionRepository = electionRepository;
    }

    @Scheduled(fixedRate = 30_000)
    @Transactional
    public void syncStatuses() {
        LocalDateTime now = LocalDateTime.now();

        // Anything past its end time becomes CLOSED
        for (Election e : electionRepository
                .findByStatusNotAndEndTimeLessThanEqual(Election.ElectionStatus.CLOSED, now)) {
            e.setStatus(Election.ElectionStatus.CLOSED);
        }

        // Upcoming elections whose start time has arrived become ACTIVE
        for (Election e : electionRepository
                .findByStatusAndStartTimeLessThanEqual(Election.ElectionStatus.UPCOMING, now)) {
            e.setStatus(Election.ElectionStatus.ACTIVE);
        }
    }
}