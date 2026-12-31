package org.example.lmsservice.auth.service;

import org.example.lmsservice.auth.dto.RegisterRequest;
import org.example.lmsservice.common.config.LmsProperties;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.user.entity.LmsUser;
import org.example.lmsservice.user.repository.UserRepository;
import org.example.lmsservice.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private LmsProperties properties;
    @InjectMocks
    private AuthService authService;

    @Test
    void registerAlwaysCreatesStudentAndHashesPassword() {
        RegisterRequest request = new RegisterRequest("Student Name", "STUDENT@example.com", "pass1234", null);
        when(userRepository.existsByEmailIgnoreCase("student@example.com")).thenReturn(false);
        when(passwordEncoder.encode("pass1234")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(LmsUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = authService.register(request);

        assertEquals(UserRole.STUDENT, response.role());
        assertEquals("student@example.com", response.email());
        verify(passwordEncoder).encode("pass1234");
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() {
        when(userRepository.existsByEmailIgnoreCase("student@example.com")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () ->
                authService.register(new RegisterRequest("Student Name", "student@example.com", "pass1234", null)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("EMAIL_ALREADY_EXISTS", exception.getCode());
    }

    @Test
    void unknownEmailUsesGenericCredentialError() {
        when(userDetailsService.loadUserByUsername("missing@example.com"))
                .thenThrow(new UsernameNotFoundException("not found"));

        ApiException exception = assertThrows(ApiException.class,
                () -> authService.login("missing@example.com", "wrong123"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals("Invalid email or password", exception.getMessage());
    }

    @Test
    void wrongPasswordUsesGenericCredentialError() {
        LmsUser user = new LmsUser();
        user.setEmail("student@example.com");
        user.setPassword("stored-hash");
        when(userDetailsService.loadUserByUsername(eq("student@example.com"))).thenReturn(user);
        when(passwordEncoder.matches("wrong123", "stored-hash")).thenReturn(false);

        ApiException exception = assertThrows(ApiException.class,
                () -> authService.login("student@example.com", "wrong123"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals("Invalid email or password", exception.getMessage());
    }
}