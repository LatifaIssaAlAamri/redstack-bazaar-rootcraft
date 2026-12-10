package com.redstack.redstackbazaar.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ScanUpdateRequest {
    @NotNull
    @Size(max = 10000)
    public String sequence;

}
