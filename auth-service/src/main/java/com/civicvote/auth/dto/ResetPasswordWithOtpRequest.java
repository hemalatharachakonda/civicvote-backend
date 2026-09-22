// ResetPasswordWithOtpRequest.java
package com.civicvote.auth.dto;
import lombok.Data;
@Data
public class ResetPasswordWithOtpRequest {
    private String email;
    private String otp;
    private String newPassword;
}