package com.civicvote.auth;

import com.civicvote.auth.model.User;
import com.civicvote.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("admin@civicvote.com")) {
            User admin = new User();
            admin.setName("Default Admin");
            admin.setEmail("admin@civicvote.com");
            admin.setPassword(passwordEncoder.encode("Admin@123"));
            admin.setRole(User.Role.ADMIN);
            admin.setActive(true);
            admin.setMustChangePassword(false);

            userRepository.save(admin);
            System.out.println("Seeded default admin: admin@civicvote.com / Admin@123");
        }
    }
}