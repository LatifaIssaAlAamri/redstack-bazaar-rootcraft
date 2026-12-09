package com.redstack.redstackbazaar.dto;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import java.util.UUID;


public class UserResponse {

    public UUID userId;

    public String fullName;

    public String email;

    public Role role;

    public boolean enabled;

    public UUID vendorId;

    public VendorStatus vendorStatus;

    public String message;
}
