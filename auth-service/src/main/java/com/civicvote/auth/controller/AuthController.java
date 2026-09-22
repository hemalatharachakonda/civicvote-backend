package com.civicvote.auth.controller;

import com.civicvote.auth.dto.ChangePasswordRequest;
import com.civicvote.auth.dto.VoterListResponse;
import com.civicvote.auth.dto.ForgotPasswordRequest;
import com.civicvote.auth.dto.VerifyOtpRequest;
import com.civicvote.auth.dto.ResetPasswordWithOtpRequest;
import com.civicvote.auth.dto.ProfileResponse;
import com.civicvote.auth.dto.CreateVoterRequest;
import com.civicvote.auth.dto.LoginRequest;
import com.civicvote.auth.dto.LoginResponse;
import com.civicvote.auth.dto.VoterResponse;
import com.civicvote.auth.model.User;
import com.civicvote.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request, User.Role.VOTER));
    }

    @PostMapping("/admin-login")
    public ResponseEntity<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request, User.Role.ADMIN));
    }

    @PostMapping("/admin/create-voter")
    public ResponseEntity<VoterResponse> createVoter(@RequestBody CreateVoterRequest request) {
        return ResponseEntity.ok(authService.createVoter(request));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        authService.changePassword(email, request);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Void> verifyOtp(@RequestBody VerifyOtpRequest request) {
        authService.verifyOtp(request.getEmail(), request.getOtp());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@RequestBody ResetPasswordWithOtpRequest request) {
        authService.resetPasswordWithOtp(request.getEmail(), request.getOtp(), request.getNewPassword());
        return ResponseEntity.ok().build();
    }
    
    @GetMapping("/me")
    public ResponseEntity<ProfileResponse> getMyProfile() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(authService.getProfile(email));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", ex.getMessage()));
    }
    
    @GetMapping("/admin/voters/count")
    public ResponseEntity<Long> getVoterCount() {
        return ResponseEntity.ok(authService.countVoters());
    }
    
    @GetMapping("/voters/count")
    public ResponseEntity<Long> getEligibleVoterCount(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String organization,
            @RequestParam(required = false) String city) {
        return ResponseEntity.ok(authService.countEligibleVoters(state, organization, city));
    }
    
    @GetMapping("/admin/voters")
    public ResponseEntity<java.util.List<VoterListResponse>> getAllVoters() {
        return ResponseEntity.ok(authService.getAllVoters());
    }

    @PatchMapping("/admin/voters/{id}")
    public ResponseEntity<VoterListResponse> toggleVoterActive(
            @PathVariable Long id, @RequestBody java.util.Map<String, Boolean> body) {
        return ResponseEntity.ok(authService.toggleVoterActive(id, body.get("isActive")));
    }
}