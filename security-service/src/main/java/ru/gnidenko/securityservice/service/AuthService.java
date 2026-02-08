package ru.gnidenko.securityservice.service;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CachePut;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.gnidenko.securityservice.dto.AuthRequest;
import ru.gnidenko.securityservice.dto.AuthResponse;
import ru.gnidenko.securityservice.exception.DataValidationException;
import ru.gnidenko.securityservice.exception.NotFoundException;
import ru.gnidenko.securityservice.mapper.UserCredentialMapper;
import ru.gnidenko.securityservice.model.UserCredential;
import ru.gnidenko.securityservice.repo.UserCredentialRepo;
import ru.gnidenko.securityservice.repo.UserRoleRepo;
import ru.gnidenko.securityservice.service.assymetric.JwtProducer;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserCredentialRepo repo;
    private final UserRoleRepo roleRepo;
    private final UserCredentialMapper mapper;
    private final JwtProducer jwtProducer;
    private final PasswordEncoder passwordEncoder;

    @CachePut(key = "#id", value = "users")
    @Transactional(
        isolation = Isolation.READ_COMMITTED,
        propagation = Propagation.REQUIRED
    )
    public AuthResponse register(AuthRequest request) {
        if (repo.findByUsername(request.getUsername()).isPresent()) {
            throw new DataValidationException("Username is already in use");
        }
        if (repo.findByEmail(request.getEmail()).isPresent()) {
            throw new DataValidationException("Email is already in use");
        }
        UserCredential userCredential = mapper.toUserCredential(request);
        userCredential.setPassword(passwordEncoder.encode(userCredential.getPassword()));
        userCredential.setCreatedAt(LocalDateTime.now());
        userCredential.setUpdatedAt(LocalDateTime.now());
        userCredential.setRoles(Set.of(
            roleRepo.findByRole("USER")
                .orElseThrow(() -> new NotFoundException("Role not found"))
        ));

        userCredential = repo.save(userCredential);
        AuthResponse response = mapper.toAuthRespone(userCredential);
        response.setToken(jwtProducer.createToken(userCredential));

        return response;
    }

    public AuthResponse login(UserCredential userCredential){
        AuthResponse response = new AuthResponse();
        response.setToken(jwtProducer.createToken(userCredential));
        response.setUsername(userCredential.getUsername());
        return response;
    }
}
