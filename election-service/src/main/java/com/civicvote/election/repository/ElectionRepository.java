package com.civicvote.election.repository;

import com.civicvote.election.model.Election;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ElectionRepository extends JpaRepository<Election, Long> {
    long countByStatus(Election.ElectionStatus status);
}
