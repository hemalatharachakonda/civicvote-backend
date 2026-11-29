package com.civicvote.auth.dto;

import lombok.Data;

/**
 * Admin registers a voter with identity details only.
 * There is deliberately NO password field: the voter sets their own
 * password later through the email activation flow.
 */
@Data
public class CreateVoterRequest {
    private String name;
    private String email;
    private String state;
    private String city;
    private String organization;
}
