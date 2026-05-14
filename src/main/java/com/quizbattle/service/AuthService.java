package com.quizbattle.service;

import com.quizbattle.dto.*;
import com.quizbattle.entity.User;
import com.quizbattle.repository.UserRepository;
import com.quizbattle.security.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    /**
     * Register a new user account.
     */
    @Transactional
    public MessageResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return MessageResponse.error("Username '" + request.getUsername() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            return MessageResponse.error("Email '" + request.getEmail() + "' is already in use");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(User.Role.ROLE_USER)
                .enabled(true)
                .build();

        userRepository.save(user);
        return MessageResponse.success("Registration successful! Welcome to Quiz Battle.");
    }

    /**
     * Authenticate user and return JWT.
     */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found after auth"));

        return new AuthResponse(
                jwt,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                false
        );
    }

    /**
     * Generate a guest session with a temporary UUID-based identity.
     * No database record is created per AGENTS.md rules.
     */
    public AuthResponse loginAsGuest() {
        String guestId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String guestUsername = "Guest_" + guestId;

        String jwt = jwtUtils.generateTokenForUsername(guestUsername, true);

        return new AuthResponse(
                jwt,
                null,
                guestUsername,
                null,
                "ROLE_GUEST",
                true
        );
    }
}
