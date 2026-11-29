package com.civicvote.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProfileResponse {
    private Long userId;
    private String name;
    private String email;
    private String role;
    private String state;
    private String organization;
    private String city;
    // Live account state, read by the Voting Service before it accepts a vote
    private boolean active;
    private boolean mustChangePassword;
}
