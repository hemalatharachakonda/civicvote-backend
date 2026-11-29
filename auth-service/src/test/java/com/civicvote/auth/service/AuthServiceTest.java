package com.civicvote.auth.service;

import com.civicvote.auth.dto.CreateVoterRequest;
import com.civicvote.auth.model.PasswordResetOtp;
import com.civicvote.auth.model.User;
import com.civicvote.auth.repository.PasswordResetOtpRepository;
import com.civicvote.auth.repository.UserRepository;
import com.civicvote.auth.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private PasswordResetOtpRepository otpRepository;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private AuthService authService;

    private User activeVoter(String email) {
        User u = new User();
        u.setEmail(email);
        u.setRole(User.Role.VOTER);
        u.setActive(true);
        u.setMustChangePassword(true);
        return u;
    }

    private PasswordResetOtp validOtp(String email, String code) {
        PasswordResetOtp r = new PasswordResetOtp();
        r.setEmail(email);
        r.setOtpCode(code);
        r.setExpiryTime(LocalDateTime.now().plusMinutes(5));
        r.setUsed(false);
        r.setAttempts(0);
        return r;
    }

    @Test
    void adminCreatedVoterGetsARandomPasswordNobodyKnows() {
        CreateVoterRequest request = new CreateVoterRequest();
        request.setName("New Voter");
        request.setEmail("new@civicvote.com");
        request.setState("Telangana");
        request.setCity("Hyderabad");
        request.setOrganization("TechNova Pvt Ltd");

        when(userRepository.existsByEmail("new@civicvote.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("ENCODED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId(9L);
            return u;
        });

        authService.createVoter(request);

        ArgumentCaptor<String> rawPassword = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(rawPassword.capture());
        assertTrue(rawPassword.getValue().length() >= 32);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("ENCODED", saved.getValue().getPassword());
        assertEquals(User.Role.VOTER, saved.getValue().getRole());
        assertTrue(saved.getValue().isMustChangePassword());

        verify(emailService).sendInvitation(eq("new@civicvote.com"), anyString());
    }

    @Test
    void forgotPasswordForUnknownEmailSendsNothing() {
        when(userRepository.findByEmail("ghost@civicvote.com")).thenReturn(Optional.empty());

        authService.forgotPassword("ghost@civicvote.com");

        verify(emailService, never()).sendOtp(anyString(), anyString());
        verify(otpRepository, never()).save(any(PasswordResetOtp.class));
    }

    @Test
    void otpIsEmailedToTheVoterAsSixDigits() {
        when(userRepository.findByEmail("voter@civicvote.com"))
                .thenReturn(Optional.of(activeVoter("voter@civicvote.com")));

        authService.forgotPassword("voter@civicvote.com");

        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("voter@civicvote.com"), otp.capture());
        assertTrue(otp.getValue().matches("\\d{6}"));
    }

    @Test
    void codeIsLockedAfterFiveWrongGuesses() {
        PasswordResetOtp record = validOtp("voter@civicvote.com", "123456");
        when(otpRepository.findTopByEmailAndUsedFalseOrderByIdDesc("voter@civicvote.com"))
                .thenReturn(Optional.of(record));

        for (int i = 0; i < 5; i++) {
            assertThrows(RuntimeException.class,
                    () -> authService.verifyOtp("voter@civicvote.com", "000000"));
        }

        // Even the correct code is now refused
        assertThrows(RuntimeException.class,
                () -> authService.verifyOtp("voter@civicvote.com", "123456"));
    }

    @Test
    void settingAPasswordWithTheCodeActivatesTheAccount() {
        User voter = activeVoter("voter@civicvote.com");
        PasswordResetOtp record = validOtp("voter@civicvote.com", "123456");
        when(otpRepository.findTopByEmailAndUsedFalseOrderByIdDesc("voter@civicvote.com"))
                .thenReturn(Optional.of(record));
        when(userRepository.findByEmail("voter@civicvote.com")).thenReturn(Optional.of(voter));
        when(passwordEncoder.encode("MyOwn@2026")).thenReturn("ENCODED_OWN");

        authService.resetPasswordWithOtp("voter@civicvote.com", "123456", "MyOwn@2026");

        assertFalse(voter.isMustChangePassword());
        assertEquals("ENCODED_OWN", voter.getPassword());
        assertTrue(record.isUsed());
    }
}
