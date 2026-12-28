package com.twitter.user.service;

import com.twitter.user.dto.RegisterRequest;
import com.twitter.user.dto.LoginRequest;
import com.twitter.user.dto.UserResponse;
import com.twitter.user.entity.User;
import com.twitter.user.repository.UserRepository;
import com.twitter.user.security.JwtService;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already exists"
            );
        }

        User user = new User();

        user.setFirstname(request.firstname());
        user.setLastname(request.lastname());
        user.setEmail(request.email());
        user.setPhoneNumber(request.phone_number());
        user.setPassword(
            passwordEncoder.encode(request.password())
        );
        user.setRole(request.role());

        return UserResponse.from(userRepository.save(user));
    }

    public Map<String, String> login(LoginRequest request) {

        User user = userRepository.findByEmail(request.email())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            ));

        if (!passwordEncoder.matches(
            request.password(),
            user.getPassword()
        )) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        String token = jwtService.generateToken(
            user.getId(),
            user.getRole()
        );

        return Map.of(
            "access_token", token,
            "token_type", "bearer"
        );
    }

    public UserResponse getUser(Long id) {

        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found"
            ));

        return UserResponse.from(user);
    }
}