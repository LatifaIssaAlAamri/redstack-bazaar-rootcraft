package com.redstack.redstackbazaar.model;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.LocalDateTime;


@Entity
@Table(name = "SCAN_RECORD")
public class ScanRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private LocalDateTime timestamp;
    @Column(nullable = false)
    private String sourceIp;
    @Lob
    private String input;
    @Lob
    private String output;
    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    private Product product;
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;
    private int unitsAdded;
    private int stockNow;
    @Version
    private Long version;

    public ScanRecord() { }

    public UUID getId() { return id; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getSourceIp() { return sourceIp; }
    public void setSourceIp(String sourceIp) {
        this.sourceIp = sourceIp;
    }

    public String getInput() { return input; }
    public void setInput(String input) {
        this.input = input;
    }

    public String getOutput() { return output; }
    public void setOutput(String output) {
        this.output = output;
    }

    public Product getProduct() { return product; }
    public void setProduct(Product product) {
        this.product = product;
    }

    public AppUser getUser() { return user; }
    public void setUser(AppUser user) {
        this.user = user;
    }

    public int getUnitsAdded() { return unitsAdded; }
    public void setUnitsAdded(int unitsAdded) {
        this.unitsAdded = unitsAdded;
    }

    public int getStockNow() { return stockNow; }
    public void setStockNow(int stockNow) {
        this.stockNow = stockNow;
    }

}
