package com.civicvote.auth.dto;

import lombok.Data;

@Data
public class CreateVoterRequest {
    private String name;
    private String email;
    private String password;
    private String state;
    private String city;
    private String organization;
}