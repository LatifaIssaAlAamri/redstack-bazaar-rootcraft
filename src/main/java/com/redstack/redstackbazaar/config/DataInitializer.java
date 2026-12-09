package com.redstack.redstackbazaar.config;



import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final VendorRepository vendorRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.demo.password}")
    private String demoPassword;

    public DataInitializer(
            UserRepository userRepository,
            VendorRepository vendorRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.vendorRepository = vendorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (adminEmail.isBlank()
                || adminPassword.isBlank()
                || demoPassword.isBlank()) {

            throw new IllegalStateException(
                    "Demo environment variables are required");
        }

        boolean usersEmpty = userRepository.count() == 0;

        if (userRepository.findByEmail(adminEmail.trim()).isEmpty()) {
            createUser("Administrator", adminEmail, adminPassword, Role.ADMIN);
        }

        if (usersEmpty) {
            createDemoUser("Salma", "customer@redstack.om", Role.CUSTOMER);
            createDemoUser("Khalid", "staff@redstack.om", Role.STAFF);
        }

        if (vendorRepository.count() == 0) {
            createVendor("Aisha", "vendor1@redstack.om", "Aisha Fashion");
            createVendor("Ahmed", "vendor2@redstack.om", "Ahmed Electronics");
            createVendor("Mariam", "vendor3@redstack.om", "Mariam Store");
        }
    }

    private AppUser createDemoUser(String fullName, String email, Role role) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> createUser(fullName, email, demoPassword, role));
    }

    private AppUser createUser(
            String fullName,
            String email,
            String password,
            Role role) {

        AppUser user = new AppUser(
                fullName,
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(password),
                role);

        return userRepository.save(user);
    }

    private void createVendor(
            String fullName,
            String email,
            String shopName) {

        AppUser user = createDemoUser(fullName, email, Role.VENDOR);

        if (user.getRole() != Role.VENDOR) {
            log.warn("Demo vendor email belongs to a different role: {}", email);
            return;
        }

        VendorProfile vendor = new VendorProfile(
                shopName, user);

        vendor.setStatus(VendorStatus.APPROVED);

        vendorRepository.save(vendor);
        log.info("Created demo vendor {}", email);
    }
}
