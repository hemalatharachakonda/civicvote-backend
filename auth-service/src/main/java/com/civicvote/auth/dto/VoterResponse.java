package com.civicvote.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VoterResponse {
    private Long userId;
    private String name;
    private String email;
    private String role;
}