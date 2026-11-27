package com.civicvote.election.repository;

import com.civicvote.election.model.Election;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ElectionRepository extends JpaRepository<Election, Long> {
    long countByStatus(Election.ElectionStatus status);

    List<Election> findByStatusAndStartTimeLessThanEqual(Election.ElectionStatus status, LocalDateTime time);

    List<Election> findByStatusNotAndEndTimeLessThanEqual(Election.ElectionStatus status, LocalDateTime time);
}