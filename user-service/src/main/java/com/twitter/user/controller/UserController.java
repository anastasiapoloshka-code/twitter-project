package com.twitter.user.controller;

import com.twitter.user.dto.RegisterRequest;
import com.twitter.user.dto.LoginRequest;
import com.twitter.user.dto.UserResponse;
import com.twitter.user.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of("message", "UserService is running");
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "OK");
    }

    @PostMapping("/users/register")
    public ResponseEntity<UserResponse> register(
        @Valid @RequestBody RegisterRequest request
    ) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(userService.register(request));
    }

    @PostMapping("/users/login")
    public Map<String, String> login(
        @Valid @RequestBody LoginRequest request
    ) {
        return userService.login(request);
    }

    @GetMapping("/users/{userId}")
    public UserResponse getUser(@PathVariable Long userId) {
        return userService.getUser(userId);
    }

    @GetMapping("/users/me")
    public UserResponse getMyProfile(
        @AuthenticationPrincipal Long userId
    ) {
        return userService.getUser(userId);
    }
}
