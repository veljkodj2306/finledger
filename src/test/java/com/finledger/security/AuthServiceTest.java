package com.finledger.security;


import com.finledger.exception.DuplicateResourceException;
import com.finledger.user.User;
import com.finledger.user.UserRepository;
import com.finledger.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;


    @Test
    void register_shouldHashPasswordSaveUserAndReturnToken_whenEmailIsAvailable() {

        User user = createUser();

        RegisterRequest request = new RegisterRequest(" Ana@finledger.com", "password", "FullName");

        when(userRepository.existsByEmailIgnoreCase("ana@finledger.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(passwordEncoder.encode(request.password())).thenReturn("hashedPassword");

        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);


        AuthResponse response = authService.register(request);


        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(900L);

        verify(passwordEncoder).encode("password");
        verify(userRepository).save(any(User.class));


    }


    @Test
    void register_shouldThrowDuplicateResourceException_whenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest(" Ana@finledger.com", "password", "FullName");

        when(userRepository.existsByEmailIgnoreCase("ana@finledger.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request)).isInstanceOf(DuplicateResourceException.class);

        verifyNoInteractions(passwordEncoder, jwtService);
        verify(userRepository, never()).save(any());

    }

    @Test
    void login_shouldReturnToken_whenCredentialsAreValid() {
        LoginRequest request = new LoginRequest(" Ana@finledger.com", "password");

        User user = createUser();
        when(userRepository.findByEmailIgnoreCase("ana@finledger.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.password(), user.getPasswordHash())).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(900L);


    }


    @Test
    void login_shouldThrowBadCredentialsException_whenUserNotFound() {

        LoginRequest request = new LoginRequest(" Ana@finledger.com", "password");

        when(userRepository.findByEmailIgnoreCase("ana@finledger.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(passwordEncoder, jwtService);

    }

    @Test
    void login_shouldThrowBadCredentialsException_whenPasswordDoesNotMatch() {
        LoginRequest request = new LoginRequest(" Ana@finledger.com", "password");

        User user = createUser();

        when(userRepository.findByEmailIgnoreCase("ana@finledger.com")).thenReturn(Optional.of(user));

        when(passwordEncoder.matches(request.password(), user.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(jwtService);



    }


    private User createUser() {
        User user = new User("ana@finledger.com", "passwordHash", UserRole.USER, "Ana");
        ReflectionTestUtils.setField(user, "id", 5L);

        return user;

    }

}
