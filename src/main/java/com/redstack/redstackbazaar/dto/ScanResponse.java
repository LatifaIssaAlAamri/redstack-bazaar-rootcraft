package com.redstack.redstackbazaar.dto;

import java.util.UUID;
import java.util.List;
import java.time.LocalDateTime;

public class ScanResponse {
    public UUID scanId;
    public UUID productId;
    public LocalDateTime timestamp;
    public String sourceIp;
    public String input;
    public List<Integer> boxes;
    public int unitsAdded;
    public int stockNow;
    public String scannedBy;

}
