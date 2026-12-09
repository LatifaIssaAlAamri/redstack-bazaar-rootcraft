package com.redstack.redstackbazaar.service;



import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserRepository userRepository;
    private final VendorRepository vendorRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            VendorRepository vendorRepository) {

        this.userRepository = userRepository;
        this.vendorRepository = vendorRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "User not found"));

        String role = user.getRole().name();

        if (user.getRole() == Role.VENDOR) {

            VendorProfile vendor = vendorRepository
                    .findByUserId(user.getId())
                    .orElse(null);

            if (vendor == null
                    || vendor.getStatus() != VendorStatus.APPROVED) {

                return User.withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .authorities(new String[0])
                        .disabled(!user.isEnabled())
                        .build();
            }
        }

        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles(role)
                .disabled(!user.isEnabled())
                .build();
    }
}
