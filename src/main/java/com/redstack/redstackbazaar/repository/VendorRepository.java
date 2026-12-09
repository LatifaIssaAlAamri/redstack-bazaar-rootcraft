package com.redstack.redstackbazaar.repository;

import com.redstack.redstackbazaar.model.VendorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface VendorRepository
        extends JpaRepository<VendorProfile, UUID> {

    @Query("SELECT v FROM VendorProfile v WHERE v.user.id = :userId")
    Optional<VendorProfile> findByUserId(
            @Param("userId") UUID userId);
}
