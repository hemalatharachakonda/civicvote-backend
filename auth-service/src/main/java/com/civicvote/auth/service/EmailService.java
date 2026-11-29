package com.civicvote.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:}")
    private String from;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /** One-time code used both to activate a new account and to reset a forgotten password. */
    public void sendOtp(String to, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("Your CivicVote verification code");
        message.setText(
                "Your CivicVote verification code is: " + otp + "\n\n"
              + "It expires in 10 minutes. Use it to set your own password.\n"
              + "If you did not request this, you can ignore this email.");
        mailSender.send(message);
    }

    /** Sent when an admin registers a voter. Contains no password and no code. */
    public void sendInvitation(String to, String name) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("You have been registered to vote on CivicVote");
        message.setText(
                "Hello " + name + ",\n\n"
              + "An administrator has registered you as a voter.\n"
              + "To activate your account, open " + frontendUrl + "/forgot-password?activate=1 ,\n"
              + "enter this email address, and set your own password using the code we send you.\n\n"
              + "Nobody else will ever see your password. Until you activate your account you cannot vote.");
        mailSender.send(message);
    }
}
