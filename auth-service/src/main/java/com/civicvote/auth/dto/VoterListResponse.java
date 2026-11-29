package com.civicvote.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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

    @JsonProperty("isActive")
    private boolean active;

    // true once the voter has set their own password
    private boolean activated;
}
