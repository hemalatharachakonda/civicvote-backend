package com.civicvote.election.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VoterProfile {
    private Long userId;
    private String name;
    private String email;
    private String role;
    private String state;
    private String organization;
    private String city;
}