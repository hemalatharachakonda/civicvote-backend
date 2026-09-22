package com.civicvote.auth.service;

import com.civicvote.auth.dto.ChangePasswordRequest;
import com.civicvote.auth.dto.VoterListResponse;
import com.civicvote.auth.dto.ForgotPasswordRequest;
import com.civicvote.auth.dto.VerifyOtpRequest;
import com.civicvote.auth.dto.ResetPasswordWithOtpRequest;
import com.civicvote.auth.repository.PasswordResetOtpRepository;
import java.time.LocalDateTime;
import java.util.Random;
import com.civicvote.auth.dto.CreateVoterRequest;
import com.civicvote.auth.dto.LoginRequest;
import com.civicvote.auth.dto.LoginResponse;
import com.civicvote.auth.dto.VoterResponse;
import com.civicvote.auth.model.User;
import com.civicvote.auth.model.PasswordResetOtp;
import com.civicvote.auth.repository.UserRepository;
import com.civicvote.auth.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.civicvote.auth.dto.ProfileResponse;
@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;
	private final PasswordResetOtpRepository otpRepository;

	public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
	                    JwtUtil jwtUtil, PasswordResetOtpRepository otpRepository) {
	    this.userRepository = userRepository;
	    this.passwordEncoder = passwordEncoder;
	    this.jwtUtil = jwtUtil;
	    this.otpRepository = otpRepository;
	}

    public LoginResponse login(LoginRequest request, User.Role expectedRole) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        if (user.getRole() != expectedRole) {
            throw new RuntimeException("Invalid email or password");
        }

        if (!user.isActive()) {
            throw new RuntimeException("This account has been deactivated");
        }

        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole().name(),
                user.isMustChangePassword()
        );

        return new LoginResponse(token, user.isMustChangePassword());
    }

    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
    }
    
    public ProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return new ProfileResponse(
                user.getUserId(), user.getName(), user.getEmail(),
                user.getRole().name(), user.getState(), user.getOrganization(),
                user.getCity()
        );
    }

    public VoterResponse createVoter(CreateVoterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("A user with this email already exists");
        }

        User voter = new User();
        voter.setName(request.getName());
        voter.setEmail(request.getEmail());
        voter.setPassword(passwordEncoder.encode(request.getPassword()));
        voter.setRole(User.Role.VOTER);
        voter.setState(request.getState());
        voter.setOrganization(request.getOrganization());
        voter.setCity(request.getCity());
        voter.setActive(true);
        voter.setMustChangePassword(true);

        User saved = userRepository.save(voter);
        return new VoterResponse(saved.getUserId(), saved.getName(), saved.getEmail(), saved.getRole().name());
    }
    
    public long countVoters() {
        return userRepository.countByRole(User.Role.VOTER);
    }
    

 // add otpRepository to the constructor, alongside your existing fields

 public void forgotPassword(String email) {
     User user = userRepository.findByEmail(email)
             .orElseThrow(() -> new RuntimeException("No account found with this email"));

     String otp = String.format("%06d", new Random().nextInt(1_000_000));

     PasswordResetOtp record = new PasswordResetOtp();
     record.setEmail(user.getEmail());
     record.setOtpCode(otp);
     record.setExpiryTime(LocalDateTime.now().plusMinutes(10));
     record.setUsed(false);
     otpRepository.save(record);

     // DEV MODE ONLY: no email/SMS provider is configured, so the OTP is
     // just printed to this service's console. For your review demo, read
     // it from here. A real deployment would send this via an email/SMS API.
     System.out.println("[DEV MODE] Password reset OTP for " + email + ": " + otp + " (expires in 10 min)");
 }

 public void verifyOtp(String email, String otp) {
     PasswordResetOtp record = otpRepository
             .findTopByEmailAndOtpCodeAndUsedFalseOrderByIdDesc(email, otp)
             .orElseThrow(() -> new RuntimeException("Invalid or expired OTP"));

     if (record.getExpiryTime().isBefore(LocalDateTime.now())) {
         throw new RuntimeException("Invalid or expired OTP");
     }
     // Valid - not marked used yet; resetPassword does the final check + consumes it
 }

 public void resetPasswordWithOtp(String email, String otp, String newPassword) {
     PasswordResetOtp record = otpRepository
             .findTopByEmailAndOtpCodeAndUsedFalseOrderByIdDesc(email, otp)
             .orElseThrow(() -> new RuntimeException("Invalid or expired OTP"));

     if (record.getExpiryTime().isBefore(LocalDateTime.now())) {
         throw new RuntimeException("Invalid or expired OTP");
     }

     User user = userRepository.findByEmail(email)
             .orElseThrow(() -> new RuntimeException("User not found"));
     user.setPassword(passwordEncoder.encode(newPassword));
     user.setMustChangePassword(false);
     userRepository.save(user);

     record.setUsed(true);
     otpRepository.save(record);
 }
 
 public long countEligibleVoters(String state, String organization, String city) {
	    if (organization != null && !organization.isBlank()) {
	        return userRepository.countByRoleAndOrganizationAndCityAndState(User.Role.VOTER, organization, city, state);
	    }
	    if (state != null && !state.isBlank()) {
	        return userRepository.countByRoleAndState(User.Role.VOTER, state);
	    }
	    return 0;
	}
 
 public java.util.List<VoterListResponse> getAllVoters() {
	    return userRepository.findByRole(User.Role.VOTER).stream()
	            .map(v -> new VoterListResponse(v.getUserId(), v.getName(), v.getEmail(),
	                    v.getState(), v.getOrganization(), v.getCity(), v.isActive()))
	            .collect(java.util.stream.Collectors.toList());
	}

	public VoterListResponse toggleVoterActive(Long voterId, boolean isActive) {
	    User voter = userRepository.findById(voterId)
	            .orElseThrow(() -> new RuntimeException("Voter not found"));
	    voter.setActive(isActive);
	    User saved = userRepository.save(voter);
	    return new VoterListResponse(saved.getUserId(), saved.getName(), saved.getEmail(),
	            saved.getState(), saved.getOrganization(), saved.getCity(), saved.isActive());
	}
}