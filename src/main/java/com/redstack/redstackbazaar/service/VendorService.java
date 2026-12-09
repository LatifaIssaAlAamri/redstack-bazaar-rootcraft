package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.VendorResponse;
import com.redstack.redstackbazaar.dto.VendorStatusRequest;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class VendorService {

    private static final Logger log =
            LoggerFactory.getLogger(VendorService.class);

    private final VendorRepository vendorRepository;

    public VendorService(VendorRepository vendorRepository) {

        this.vendorRepository = vendorRepository;
    }

    public List<VendorResponse> getAllVendors() {

        return vendorRepository.findAll()
                .stream()
                .map(vendor -> toResponse(
                        vendor, "Vendor exists"))
                .toList();
    }

    @Transactional
    public VendorResponse updateVendorStatus(
            UUID vendorId,
            VendorStatusRequest request) {

        VendorProfile vendor = vendorRepository
                .findById(vendorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vendor not found"));

        if (vendor.getUser().getRole() != Role.VENDOR) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User does not have the vendor role");
        }

        if (request.status == VendorStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admin must approve or block the vendor");
        }

        vendor.setStatus(request.status);

        vendorRepository.save(vendor);

        if (request.status == VendorStatus.BLOCKED) {

            log.warn("Vendor {} has been blocked", vendorId);

        } else {

            log.info("Vendor {} has been approved", vendorId);
        }

        return toResponse(
                vendor, "Vendor status updated successfully");
    }

    private VendorResponse toResponse(
            VendorProfile vendor,
            String message) {

        VendorResponse response = new VendorResponse();

        response.vendorId = vendor.getId();
        response.userId = vendor.getUser().getId();
        response.shopName = vendor.getShopName();
        response.status = vendor.getStatus();
        response.message = message;

        return response;
    }
}
