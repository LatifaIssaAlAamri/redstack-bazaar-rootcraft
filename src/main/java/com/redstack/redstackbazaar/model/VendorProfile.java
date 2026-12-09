package com.redstack.redstackbazaar.model;
import com.redstack.redstackbazaar.enums.VendorStatus;
import jakarta.persistence.*;
import java.util.UUID;


@Entity
@Table(name = "VENDOR_PROFILE")
public class VendorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String shopName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VendorStatus status;

    @OneToOne
    @JoinColumn(name = "user_id",
            nullable = false,
            unique = true)
    private AppUser user;

    public VendorProfile() {

    }

    public VendorProfile(String shopName, AppUser user) {

        this.shopName = shopName;
        this.user = user;
        this.status = VendorStatus.PENDING;
    }

    public UUID getId() {

        return id;
    }

    public String getShopName() {

        return shopName;
    }

    public void setShopName(String shopName) {

        this.shopName = shopName;
    }

    public VendorStatus getStatus() {

        return status;
    }

    public void setStatus(VendorStatus status) {

        this.status = status;
    }

    public AppUser getUser() {

        return user;
    }

    public void setUser(AppUser user) {

        this.user = user;
    }
}
