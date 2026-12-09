package com.redstack.redstackbazaar.model;

import com.redstack.redstackbazaar.enums.Category;
import jakarta.persistence.Column;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;


@Entity
@Table(name = "PRODUCT")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private Long version;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vendor_id", nullable = false)
    private VendorProfile vendor;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false, precision = 19, scale = 3)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;


    @Column(name = "clothing_size")
    private String size;

    private Integer warrantyMonths;

    private String material;

    private Integer minAge;

    public Product() {
    }

    public UUID getId() {

        return id;
    }

    public Long getVersion() {

        return version;
    }

    public VendorProfile getVendor() {

        return vendor;
    }

    public void setVendor(VendorProfile vendor) {

        this.vendor = vendor;
    }

    public String getName() {

        return name;
    }

    public void setName(String name) {

        this.name = name;
    }

    public String getDescription() {

        return description;
    }

    public void setDescription(String description) {

        this.description = description;
    }

    public BigDecimal getPrice() {

        return price;
    }

    public void setPrice(BigDecimal price) {

        this.price = price;
    }

    public int getStock() {

        return stock;
    }

    public void setStock(int stock) {

        this.stock = stock;
    }

    public Category getCategory() {

        return category;
    }

    public void setCategory(Category category) {

        this.category = category;
    }

    public String getSize() {

        return size;
    }

    public void setSize(String size) {

        this.size = size;
    }

    public Integer getWarrantyMonths() {

        return warrantyMonths;
    }

    public void setWarrantyMonths(Integer warrantyMonths) {

        this.warrantyMonths = warrantyMonths;
    }

    public String getMaterial() {

        return material;
    }

    public void setMaterial(String material) {

        this.material = material;
    }

    public Integer getMinAge() {

        return minAge;
    }

    public void setMinAge(Integer minAge) {

        this.minAge = minAge;
    }
}

