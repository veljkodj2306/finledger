package com.finledger.security;


import com.finledger.exception.DuplicateResourceException;
import com.finledger.user.User;
import com.finledger.user.UserRepository;
import com.finledger.user.UserRole;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists");
        }

        String passwordHash = passwordEncoder.encode(request.password());

        User savedUser = userRepository.save(new User(email, passwordHash, UserRole.USER, request.fullName().trim()));

        String accessToken = jwtService.generateAccessToken(savedUser);


        return AuthResponse.bearer(accessToken, jwtService.getAccessTokenExpirationSeconds());

    }


    public AuthResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String accessToken = jwtService.generateAccessToken(user);

        return AuthResponse.bearer(accessToken, jwtService.getAccessTokenExpirationSeconds());

    }


}
