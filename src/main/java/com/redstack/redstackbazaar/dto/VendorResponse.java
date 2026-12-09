package com.redstack.redstackbazaar.dto;
import com.redstack.redstackbazaar.enums.VendorStatus;

import java.util.UUID;

public class VendorResponse {

    public UUID vendorId;

    public UUID userId;

    public String shopName;

    public VendorStatus status;

    public String message;
}
