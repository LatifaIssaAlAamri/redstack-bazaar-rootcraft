package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.RoleRequest;
import com.redstack.redstackbazaar.dto.SignupRequest;
import com.redstack.redstackbazaar.dto.UserResponse;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class UserService {

    private static final Logger log =
            LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final VendorRepository vendorRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       VendorRepository vendorRepository,
                       PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.vendorRepository = vendorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse signup(SignupRequest request) {

        String email = request.email.trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.findByEmail(email).isPresent()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists");
        }

        if (request.role != Role.CUSTOMER
                && request.role != Role.VENDOR) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Signup is only allowed for customers and vendors");
        }

        if (request.password.getBytes(
                StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password is too long");
        }

        if (request.role == Role.VENDOR) {

            validateShopName(request.shopName);
        }

        AppUser user = new AppUser(
                request.fullName,
                email,
                passwordEncoder.encode(request.password),
                request.role);

        userRepository.save(user);

        if (request.role == Role.VENDOR) {

            VendorProfile vendor = new VendorProfile(
                    request.shopName, user);

            vendorRepository.save(vendor);
        }

        log.info("New user registered with role {}",
                user.getRole());

        return toResponse(user, "User registered successfully");
    }

    public AppUser findUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
    }

    public UserResponse getCurrentUser(String email) {

        AppUser user = findUserByEmail(email);

        return toResponse(user, "User exists");
    }

    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(user -> toResponse(user, "User exists"))
                .toList();
    }

    @Transactional
    public UserResponse updateRole(UUID userId,
                                   RoleRequest request,
                                   String adminEmail) {

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (user.getEmail().equalsIgnoreCase(adminEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admin cannot change their own role");
        }

        if (request.role == Role.VENDOR) {

            VendorProfile vendor = vendorRepository
                    .findByUserId(userId)
                    .orElse(null);

            if (vendor == null) {

                validateShopName(request.shopName);

                vendor = new VendorProfile(
                        request.shopName, user);

                vendorRepository.save(vendor);

            } else if (user.getRole() != Role.VENDOR) {

                vendor.setStatus(VendorStatus.PENDING);

                vendorRepository.save(vendor);
            }

        } else if (user.getRole() == Role.VENDOR) {

            vendorRepository.findByUserId(userId)
                    .ifPresent(vendor -> {

                        vendor.setStatus(VendorStatus.BLOCKED);

                        vendorRepository.save(vendor);
                    });
        }

        user.setRole(request.role);

        userRepository.save(user);

        log.info("Role updated for user {} to {}",
                userId, request.role);

        return toResponse(user, "Role updated successfully");
    }

    private void validateShopName(String shopName) {

        if (shopName == null || shopName.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shop name is required for vendors");
        }
    }

    private UserResponse toResponse(AppUser user,
                                    String message) {

        UserResponse response = new UserResponse();

        response.userId = user.getId();
        response.fullName = user.getFullName();
        response.email = user.getEmail();
        response.role = user.getRole();
        response.enabled = user.isEnabled();
        response.message = message;

        if (user.getRole() == Role.VENDOR) {

            vendorRepository.findByUserId(user.getId())
                    .ifPresent(vendor -> {

                        response.vendorId = vendor.getId();
                        response.vendorStatus = vendor.getStatus();
                    });
        }

        return response;
    }
}
