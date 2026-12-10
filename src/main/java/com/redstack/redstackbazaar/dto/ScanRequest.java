package com.redstack.redstackbazaar.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;


public class ScanRequest {
    @NotNull
    public UUID productId;
    @NotNull
    @Size(max = 10000)
    public String sequence;

}
