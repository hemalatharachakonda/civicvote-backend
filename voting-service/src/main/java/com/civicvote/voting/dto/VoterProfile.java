package com.civicvote.voting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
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
    // Live account state from the Auth Service (wrapper types so a missing value is detectable)
    private Boolean active;
    private Boolean mustChangePassword;
}
