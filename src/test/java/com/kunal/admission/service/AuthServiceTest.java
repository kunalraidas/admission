package com.kunal.admission.service;

import com.kunal.admission.datavalues.AdmissionStatus;
import com.kunal.admission.datavalues.Role;
import com.kunal.admission.dto.AuthResponse;
import com.kunal.admission.dto.LoginRequest;
import com.kunal.admission.dto.RegisterRequest;
import com.kunal.admission.model.User;
import com.kunal.admission.model.Visitor;
import com.kunal.admission.repository.UserRepository;
import com.kunal.admission.repository.VisitorRepository;
import com.kunal.admission.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock VisitorRepository visitorRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtUtil jwtUtil;

    @InjectMocks AuthService authService;

    private static RegisterRequest registerRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setName("Ravi Kumar");
        r.setEmail("ravi@example.com");
        r.setPassword("secret123");
        r.setPhone("9876543210");
        r.setCourseInterested("MCA");
        return r;
    }

    private static LoginRequest loginRequest(String password) {
        LoginRequest r = new LoginRequest();
        r.setEmail("ravi@example.com");
        r.setPassword(password);
        return r;
    }

    @Test
    void registerStoresHashedPasswordAndCreatesNewLead() {
        when(userRepository.existsByEmail("ravi@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");

        authService.register(registerRequest());

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(user.capture());
        assertThat(user.getValue().getPassword()).isEqualTo("hashed");
        assertThat(user.getValue().getRole()).isEqualTo(Role.APPLICANT);

        ArgumentCaptor<Visitor> visitor = ArgumentCaptor.forClass(Visitor.class);
        verify(visitorRepository).save(visitor.capture());
        assertThat(visitor.getValue().getEmail()).isEqualTo("ravi@example.com");
        assertThat(visitor.getValue().getStatus()).isEqualTo(AdmissionStatus.NEW);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("ravi@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("already registered");
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginWithCorrectPasswordReturnsToken() {
        User user = new User("Ravi Kumar", "ravi@example.com", "hashed", Role.APPLICANT);
        when(userRepository.findByEmail("ravi@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtUtil.generateToken("ravi@example.com", "APPLICANT")).thenReturn("jwt-token");

        AuthResponse response = authService.login(loginRequest("secret123"));

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getRole()).isEqualTo("APPLICANT");
    }

    @Test
    void loginWithWrongPasswordFails() {
        User user = new User("Ravi Kumar", "ravi@example.com", "hashed", Role.APPLICANT);
        when(userRepository.findByEmail("ravi@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(loginRequest("wrong")))
                .isInstanceOf(RuntimeException.class);
        verify(jwtUtil, never()).generateToken(any(), any());
    }
}
