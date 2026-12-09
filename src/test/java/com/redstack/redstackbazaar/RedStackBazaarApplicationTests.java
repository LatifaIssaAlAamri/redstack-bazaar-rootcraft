package com.redstack.redstackbazaar;

import com.redstack.redstackbazaar.config.SecurityConfig;
import com.redstack.redstackbazaar.controller.AdminController;
import com.redstack.redstackbazaar.controller.AuthController;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import com.redstack.redstackbazaar.service.CustomUserDetailsService;
import com.redstack.redstackbazaar.service.UserService;
import com.redstack.redstackbazaar.service.VendorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, AdminController.class})
@Import({SecurityConfig.class, CustomUserDetailsService.class})
class RedStackBazaarApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private VendorRepository vendorRepository;

    @MockBean
    private UserService userService;

    @MockBean
    private VendorService vendorService;

    @BeforeEach
    void setup() {
        AppUser customer = new AppUser("Customer", "customer@example.com",
                passwordEncoder.encode("test-password"), Role.CUSTOMER);
        AppUser admin = new AppUser("Admin", "admin@example.com",
                passwordEncoder.encode("test-password"), Role.ADMIN);
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(userRepository.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
    }

    @Test
    void noCredentialsReturns401() throws Exception {
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        mockMvc.perform(get("/api/me").with(httpBasic("customer@example.com", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validCredentialsReturn200() throws Exception {
        mockMvc.perform(get("/api/me").with(httpBasic("customer@example.com", "test-password")))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotAccessAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(httpBasic("customer@example.com", "test-password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(httpBasic("admin@example.com", "test-password")))
                .andExpect(status().isOk());
    }
}
