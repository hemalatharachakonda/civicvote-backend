package com.civicvote.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VoterListResponse {
    private Long userId;
    private String name;
    private String email;
    private String state;
    private String organization;
    private String city;
    private boolean isActive;
}