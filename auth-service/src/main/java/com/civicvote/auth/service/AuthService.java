package com.civicvote.auth.service;

import com.civicvote.auth.dto.ChangePasswordRequest;
import com.civicvote.auth.dto.CreateVoterRequest;
import com.civicvote.auth.dto.LoginRequest;
import com.civicvote.auth.dto.LoginResponse;
import com.civicvote.auth.dto.ProfileResponse;
import com.civicvote.auth.dto.VoterListResponse;
import com.civicvote.auth.dto.VoterResponse;
import com.civicvote.auth.model.PasswordResetOtp;
import com.civicvote.auth.model.User;
import com.civicvote.auth.repository.PasswordResetOtpRepository;
import com.civicvote.auth.repository.UserRepository;
import com.civicvote.auth.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final PasswordResetOtpRepository otpRepository;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();

    // Development only: also print the OTP to the console when email is not configured
    @Value("${app.otp.log-to-console:false}")
    private boolean logOtpToConsole;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, PasswordResetOtpRepository otpRepository,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.otpRepository = otpRepository;
        this.emailService = emailService;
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
                user.getCity(), user.isActive(), user.isMustChangePassword()
        );
    }

    /**
     * The admin supplies identity details only. The account is stored with a long
     * random password that nobody knows, so nobody (including the admin) can log in
     * as this voter until the voter activates the account by email and chooses
     * their own password.
     */
    public VoterResponse createVoter(CreateVoterRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new RuntimeException("Name is required");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new RuntimeException("Email is required");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("A user with this email already exists");
        }

        User voter = new User();
        voter.setName(request.getName());
        voter.setEmail(request.getEmail());
        voter.setPassword(passwordEncoder.encode(generateUnknownPassword()));
        voter.setRole(User.Role.VOTER);
        voter.setState(request.getState());
        voter.setOrganization(request.getOrganization());
        voter.setCity(request.getCity());
        voter.setActive(true);
        voter.setMustChangePassword(true); // stays true until the voter sets their own password

        User saved = userRepository.save(voter);

        try {
            emailService.sendInvitation(saved.getEmail(), saved.getName());
        } catch (Exception e) {
            // The voter can still activate from the login page; don't fail the registration
            System.err.println("Could not send invitation email to " + saved.getEmail() + ": " + e.getMessage());
        }

        return new VoterResponse(saved.getUserId(), saved.getName(), saved.getEmail(), saved.getRole().name());
    }

    private String generateUnknownPassword() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public long countVoters() {
        return userRepository.countByRole(User.Role.VOTER);
    }

    // ---------------------------------------------------------------
    // Account activation and forgotten password (same OTP flow)
    // ---------------------------------------------------------------

    public void forgotPassword(String email) {
        // Same response whether or not the email exists, so this endpoint cannot be
        // used to discover which emails are registered.
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return;
        }
        User user = userOpt.get();

        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));

        PasswordResetOtp record = new PasswordResetOtp();
        record.setEmail(user.getEmail());
        record.setOtpCode(otp);
        record.setExpiryTime(LocalDateTime.now().plusMinutes(10));
        record.setUsed(false);
        record.setAttempts(0);
        otpRepository.save(record);

        try {
            emailService.sendOtp(user.getEmail(), otp);
        } catch (Exception e) {
            System.err.println("Failed to send OTP email to " + user.getEmail() + ": " + e.getMessage());
        }

        if (logOtpToConsole) {
            System.out.println("[DEV ONLY] OTP for " + user.getEmail() + ": " + otp);
        }
    }

    public void verifyOtp(String email, String otp) {
        validateOtp(email, otp);
        // Valid - not marked used yet; resetPasswordWithOtp consumes it
    }

    public void resetPasswordWithOtp(String email, String otp, String newPassword) {
        PasswordResetOtp record = validateOtp(email, otp);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!user.isActive()) {
            throw new RuntimeException("This account has been deactivated");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false); // the voter has now chosen their own password
        userRepository.save(user);

        record.setUsed(true);
        otpRepository.save(record);
    }

    /**
     * Checks the latest unused OTP for this email. A wrong code counts as an attempt;
     * after MAX_OTP_ATTEMPTS the code is dead and a new one must be requested.
     */
    private PasswordResetOtp validateOtp(String email, String otp) {
        PasswordResetOtp record = otpRepository
                .findTopByEmailAndUsedFalseOrderByIdDesc(email)
                .orElseThrow(() -> new RuntimeException("Invalid or expired OTP"));

        if (record.getExpiryTime().isBefore(LocalDateTime.now())
                || record.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new RuntimeException("Invalid or expired OTP");
        }

        if (otp == null || !record.getOtpCode().equals(otp)) {
            record.setAttempts(record.getAttempts() + 1);
            otpRepository.save(record);
            throw new RuntimeException("Invalid or expired OTP");
        }

        return record;
    }

    // ---------------------------------------------------------------
    // Voter management
    // ---------------------------------------------------------------

    public long countEligibleVoters(String state, String organization, String city) {
        if (organization != null && !organization.isBlank()) {
            return userRepository.countByRoleAndOrganizationAndCityAndState(User.Role.VOTER, organization, city, state);
        }
        if (state != null && !state.isBlank()) {
            return userRepository.countByRoleAndState(User.Role.VOTER, state);
        }
        return 0;
    }

    public List<VoterListResponse> getAllVoters() {
        return userRepository.findByRole(User.Role.VOTER).stream()
                .map(v -> new VoterListResponse(v.getUserId(), v.getName(), v.getEmail(),
                        v.getState(), v.getOrganization(), v.getCity(),
                        v.isActive(), !v.isMustChangePassword()))
                .collect(Collectors.toList());
    }

    public VoterListResponse toggleVoterActive(Long voterId, boolean isActive) {
        User voter = userRepository.findById(voterId)
                .orElseThrow(() -> new RuntimeException("Voter not found"));
        voter.setActive(isActive);
        User saved = userRepository.save(voter);
        return new VoterListResponse(saved.getUserId(), saved.getName(), saved.getEmail(),
                saved.getState(), saved.getOrganization(), saved.getCity(),
                saved.isActive(), !saved.isMustChangePassword());
    }
}
