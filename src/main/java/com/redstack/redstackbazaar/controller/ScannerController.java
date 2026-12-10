package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.scanner.SequenceDecoder;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scanner")
public class ScannerController {

    private final SequenceDecoder decoder;

    public ScannerController(SequenceDecoder decoder) {
        this.decoder = decoder;
    }

    @Operation(security = {})
    @GetMapping("/decode")
    public ResponseEntity<List<Integer>> decode(
            @RequestParam String input) {

        return ResponseEntity.ok(decoder.decode(input));
    }
}