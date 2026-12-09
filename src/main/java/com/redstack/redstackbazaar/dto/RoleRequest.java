package com.redstack.redstackbazaar.dto;
import com.redstack.redstackbazaar.enums.Role;
import jakarta.validation.constraints.NotNull;

public class RoleRequest {

    @NotNull
    public Role role;

    public String shopName;
}
