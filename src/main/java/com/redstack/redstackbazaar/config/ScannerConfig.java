package com.redstack.redstackbazaar.config;

import com.redstack.redstackbazaar.scanner.BarcodeSequenceDecoder;
import com.redstack.redstackbazaar.scanner.SequenceDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ScannerConfig {

    @Bean
    public SequenceDecoder sequenceDecoder() {
        return new BarcodeSequenceDecoder();
    }
}