package com.civicvote.auth.repository;

import com.civicvote.auth.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
    java.util.List<User> findByRole(User.Role role);
    boolean existsByEmail(String email);
    long countByRole(User.Role role);
    long countByRoleAndState(User.Role role, String state);
    long countByRoleAndOrganization(User.Role role, String organization);
    long countByRoleAndOrganizationAndCityAndState(User.Role role, String organization, String city, String state);
}