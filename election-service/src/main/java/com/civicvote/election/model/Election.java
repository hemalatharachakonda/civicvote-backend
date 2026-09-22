package com.civicvote.election.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "elections")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Election {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long electionId;

    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    private ElectionStatus status;

    private String createdByEmail;

    @Enumerated(EnumType.STRING)
    private ElectionType electionType;

    // Only meaningful depending on electionType:
    // POLITICAL uses state only. ORGANIZATION uses organization + city + state together.
    private String state;
    private String organization;
    private String city;

    @OneToMany(mappedBy = "election", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Candidate> candidates = new ArrayList<>();

    public enum ElectionStatus {
        UPCOMING, ACTIVE, CLOSED
    }

    public enum ElectionType {
        POLITICAL, ORGANIZATION
    }
}