package com.twitter.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank
    @Size(max = 100)
    String firstname,

    @NotBlank
    @Size(max = 100)
    String lastname,

    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @Size(max = 30)
    String phone_number,

    @NotBlank
    @Size(min = 8, max = 100)
    String password,

    @NotBlank
    @Pattern(regexp = "user|producer|subscriber")
    String role
) {}
