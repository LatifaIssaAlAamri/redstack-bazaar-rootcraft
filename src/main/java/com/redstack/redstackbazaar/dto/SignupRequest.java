package com.redstack.redstackbazaar.dto;

import com.redstack.redstackbazaar.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class SignupRequest {

    @NotBlank
    public String fullName;

    @NotBlank
    @Email
    public String email;

    @NotBlank
    public String password;

    @NotNull
    public Role role;

    public String shopName;
}
