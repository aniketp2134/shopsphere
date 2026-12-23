package com.shopsphere;

import com.shopsphere.dto.AuthDtos.RegisterRequest;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.repository.RoleRepository;
import com.shopsphere.repository.UserRepository;
import com.shopsphere.security.JwtTokenProvider;
import com.shopsphere.service.AuthService;
import com.shopsphere.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerShouldRejectDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Test User");
        req.setEmail("duplicate@shopsphere.com");
        req.setPassword("secret123");

        when(userRepository.existsByEmail("duplicate@shopsphere.com")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(req));
    }
}
