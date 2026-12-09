package com.redstack.redstackbazaar.dto;
import com.redstack.redstackbazaar.enums.VendorStatus;
import jakarta.validation.constraints.NotNull;

public class VendorStatusRequest {

    @NotNull
    public VendorStatus status;
}

