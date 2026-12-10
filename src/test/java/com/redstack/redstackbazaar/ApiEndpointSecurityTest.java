package com.redstack.redstackbazaar;

import com.redstack.redstackbazaar.config.SecurityConfig;
import com.redstack.redstackbazaar.controller.AdminController;
import com.redstack.redstackbazaar.controller.AuthController;
import com.redstack.redstackbazaar.controller.InventoryController;
import com.redstack.redstackbazaar.controller.InvoiceController;
import com.redstack.redstackbazaar.controller.OrderController;
import com.redstack.redstackbazaar.controller.OrderStatusController;
import com.redstack.redstackbazaar.controller.ProductController;
import com.redstack.redstackbazaar.controller.ReportController;
import com.redstack.redstackbazaar.controller.ScannerController;
import com.redstack.redstackbazaar.dto.OrderResponse;
import com.redstack.redstackbazaar.dto.OrderStatusResponse;
import com.redstack.redstackbazaar.dto.ProductResponse;
import com.redstack.redstackbazaar.dto.ScanResponse;
import com.redstack.redstackbazaar.dto.UserResponse;
import com.redstack.redstackbazaar.dto.VendorResponse;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import com.redstack.redstackbazaar.scanner.SequenceDecoder;
import com.redstack.redstackbazaar.service.CustomUserDetailsService;
import com.redstack.redstackbazaar.service.CurrencyService;
import com.redstack.redstackbazaar.service.InvoiceService;
import com.redstack.redstackbazaar.service.OrderService;
import com.redstack.redstackbazaar.service.OrderStatusService;
import com.redstack.redstackbazaar.service.ProductService;
import com.redstack.redstackbazaar.service.ReportService;
import com.redstack.redstackbazaar.service.ScanService;
import com.redstack.redstackbazaar.service.UserService;
import com.redstack.redstackbazaar.service.VendorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Endpoint-level coverage for authentication, authorization and request
 * validation across the whole public API surface. Services are mocked so the
 * tests focus on the web layer contract only.
 */
@WebMvcTest({
        AuthController.class,
        AdminController.class,
        ProductController.class,
        OrderController.class,
        OrderStatusController.class,
        InventoryController.class,
        InvoiceController.class,
        ReportController.class,
        ScannerController.class
})
@Import({SecurityConfig.class, CustomUserDetailsService.class})
class ApiEndpointSecurityTest {

    private static final String PASSWORD = "test-password";

    private static final String VENDOR_ID = "11111111-1111-1111-1111-111111111111";
    private static final String PRODUCT_ID = "22222222-2222-2222-2222-222222222222";
    private static final String ORDER_ID = "33333333-3333-3333-3333-333333333333";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private VendorRepository vendorRepository;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private VendorService vendorService;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private CurrencyService currencyService;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private OrderStatusService orderStatusService;

    @MockitoBean
    private InvoiceService invoiceService;

    @MockitoBean
    private ScanService scanService;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private SequenceDecoder sequenceDecoder;

    private final Map<String, AppUser> users = new HashMap<>();

    @BeforeEach
    void setUp() {

        users.clear();

        AppUser customer = user("Customer", "customer@example.com", Role.CUSTOMER);
        AppUser admin = user("Admin", "admin@example.com", Role.ADMIN);
        AppUser staff = user("Staff", "staff@example.com", Role.STAFF);
        AppUser vendor = user("Vendor", "vendor@example.com", Role.VENDOR);

        when(userRepository.findByEmail(anyString()))
                .thenAnswer(invocation -> Optional.ofNullable(
                        users.get(invocation.getArgument(0))));

        VendorProfile profile = new VendorProfile("Test Shop", vendor);
        profile.setStatus(VendorStatus.APPROVED);
        when(vendorRepository.findByUserId(vendor.getId()))
                .thenReturn(Optional.of(profile));

        when(userService.findUserByEmail(anyString()))
                .thenAnswer(invocation -> users.get(invocation.getArgument(0)));

        when(productService.searchProducts(any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());
        ProductResponse product = new ProductResponse();
        product.productId = UUID.fromString(PRODUCT_ID);
        product.name = "Existing product";
        when(productService.getProduct(any())).thenReturn(product);

        when(invoiceService.getInvoices(any())).thenReturn(List.of());
        when(invoiceService.getInvoice(any(), any())).thenReturn(null);
        when(invoiceService.getInvoiceByOrder(any(), any())).thenReturn(null);

        when(orderService.myOrders(any())).thenReturn(List.of());
        when(orderService.getOrder(any(), any())).thenReturn(new OrderResponse());
        when(orderService.placeOrder(any(), any())).thenReturn(orderResponse());

        when(scanService.getScans()).thenReturn(List.of());
        when(scanService.scan(any(), any(), any(), any())).thenReturn(new ScanResponse());
        when(scanService.updateScan(any(), any(), any())).thenReturn(new ScanResponse());

        when(reportService.getTopSellingProducts()).thenReturn(List.of());
        when(reportService.getVendorRevenue()).thenReturn(List.of());
        when(reportService.getCategoryRevenue()).thenReturn(List.of());
        when(reportService.getLowStockProducts()).thenReturn(List.of());

        when(sequenceDecoder.decode("abbcc")).thenReturn(List.of(2, 6));
        when(sequenceDecoder.decode("AB"))
                .thenThrow(new IllegalArgumentException("Invalid sequence"));

        UserResponse userResponse = new UserResponse();
        userResponse.email = "customer@example.com";
        userResponse.role = Role.CUSTOMER;
        when(userService.signup(any())).thenReturn(userResponse);
        when(userService.getAllUsers()).thenReturn(List.of());

        OrderStatusResponse statusResponse = new OrderStatusResponse();
        statusResponse.orderId = UUID.fromString(ORDER_ID);
        when(orderStatusService.updateStatus(any(), any())).thenReturn(statusResponse);

        VendorResponse vendorResponse = new VendorResponse();
        vendorResponse.vendorId = UUID.fromString(VENDOR_ID);
        when(vendorService.getAllVendors()).thenReturn(List.of());
        when(vendorService.updateVendorStatus(any(), any())).thenReturn(vendorResponse);
    }

    private AppUser user(String name, String email, Role role) {
        AppUser user = new AppUser(name, email, passwordEncoder.encode(PASSWORD), role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        users.put(email, user);
        return user;
    }

    private OrderResponse orderResponse() {
        OrderResponse response = new OrderResponse();
        response.orderId = UUID.fromString(ORDER_ID);
        response.message = "Order placed successfully";
        return response;
    }

    // ---- signup / public endpoints -------------------------------------------------

    @Test
    void signupIsPublicAndReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New User","email":"new@example.com",
                                 "password":"long-enough","role":"CUSTOMER"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void signupRejectsMissingEmail() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New User","password":"long-enough","role":"CUSTOMER"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signupRejectsInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New User","email":"not-an-email",
                                 "password":"long-enough","role":"CUSTOMER"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signupRejectsMissingRole() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New User","email":"new@example.com",
                                 "password":"long-enough"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void scannerDecodeIsPublic() throws Exception {
        mockMvc.perform(get("/api/scanner/decode").param("input", "abbcc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(2))
                .andExpect(jsonPath("$[1]").value(6));
    }

    @Test
    void scannerDecodeRejectsInvalidSequence() throws Exception {
        mockMvc.perform(get("/api/scanner/decode").param("input", "AB"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void scannerDecodeRequiresInput() throws Exception {
        mockMvc.perform(get("/api/scanner/decode"))
                .andExpect(status().isBadRequest());
    }

    // ---- catalog validation --------------------------------------------------------

    @Test
    void catalogAcceptsValidSort() throws Exception {
        mockMvc.perform(get("/api/products").param("sort", "stock"))
                .andExpect(status().isOk());
    }

    @Test
    void catalogRejectsNegativePage() throws Exception {
        mockMvc.perform(get("/api/products").param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void catalogRejectsOversizedPage() throws Exception {
        mockMvc.perform(get("/api/products").param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void catalogRejectsUnknownSort() throws Exception {
        mockMvc.perform(get("/api/products").param("sort", "bogus"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void catalogRejectsUnknownCategory() throws Exception {
        mockMvc.perform(get("/api/products").param("category", "BOGUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void productDetailIsPublic() throws Exception {
        mockMvc.perform(get("/api/products/" + PRODUCT_ID).param("currency", "OMR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(PRODUCT_ID));
    }

    // ---- invoices ------------------------------------------------------------------

    @Test
    void invoicesAreVisibleToCustomers() throws Exception {
        mockMvc.perform(get("/api/invoices")
                        .with(httpBasic("customer@example.com", PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void invoicesAreVisibleToAdmins() throws Exception {
        mockMvc.perform(get("/api/invoices")
                        .with(httpBasic("admin@example.com", PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void invoicesAreForbiddenForStaff() throws Exception {
        mockMvc.perform(get("/api/invoices")
                        .with(httpBasic("staff@example.com", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invoicesAreForbiddenForVendors() throws Exception {
        mockMvc.perform(get("/api/invoices")
                        .with(httpBasic("vendor@example.com", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    // ---- inventory -----------------------------------------------------------------

    @Test
    void staffCanListScans() throws Exception {
        mockMvc.perform(get("/api/inventory/scans")
                        .with(httpBasic("staff@example.com", PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanRecordScan() throws Exception {
        mockMvc.perform(post("/api/inventory/scans")
                        .with(httpBasic("admin@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + PRODUCT_ID
                                + "\",\"sequence\":\"abbcc\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void customersCannotRecordScan() throws Exception {
        mockMvc.perform(post("/api/inventory/scans")
                        .with(httpBasic("customer@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + PRODUCT_ID
                                + "\",\"sequence\":\"abbcc\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCannotCorrectScanHistory() throws Exception {
        mockMvc.perform(patch("/api/inventory/scans/" + PRODUCT_ID)
                        .with(httpBasic("staff@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sequence\":\"abbcc\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCorrectScanHistory() throws Exception {
        mockMvc.perform(patch("/api/inventory/scans/" + PRODUCT_ID)
                        .with(httpBasic("admin@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sequence\":\"abbcc\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void scanCorrectionRequiresSequence() throws Exception {
        mockMvc.perform(patch("/api/inventory/scans/" + PRODUCT_ID)
                        .with(httpBasic("admin@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanClearScanHistory() throws Exception {
        mockMvc.perform(delete("/api/inventory/scans")
                        .with(httpBasic("admin@example.com", PASSWORD)))
                .andExpect(status().isNoContent());
    }

    @Test
    void staffCannotClearScanHistory() throws Exception {
        mockMvc.perform(delete("/api/inventory/scans")
                        .with(httpBasic("staff@example.com", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    // ---- reports -------------------------------------------------------------------

    @Test
    void adminCanReadAllReports() throws Exception {
        String[] paths = {
                "/api/admin/reports/top-products",
                "/api/admin/reports/vendor-revenue",
                "/api/admin/reports/category-revenue",
                "/api/admin/reports/low-stock"
        };
        for (String path : paths) {
            mockMvc.perform(get(path).with(httpBasic("admin@example.com", PASSWORD)))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void staffCannotReadReports() throws Exception {
        mockMvc.perform(get("/api/admin/reports/top-products")
                        .with(httpBasic("staff@example.com", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    // ---- order status --------------------------------------------------------------

    @Test
    void staffCanUpdateOrderStatus() throws Exception {
        mockMvc.perform(patch("/api/orders/" + ORDER_ID + "/status")
                        .with(httpBasic("staff@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAID\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void customersCannotUpdateOrderStatus() throws Exception {
        mockMvc.perform(patch("/api/orders/" + ORDER_ID + "/status")
                        .with(httpBasic("customer@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAID\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void orderStatusRequiresStatusField() throws Exception {
        mockMvc.perform(patch("/api/orders/" + ORDER_ID + "/status")
                        .with(httpBasic("staff@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ---- admin ---------------------------------------------------------------------

    @Test
    void staffCannotListUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .with(httpBasic("staff@example.com", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void roleUpdateRequiresRole() throws Exception {
        mockMvc.perform(patch("/api/admin/users/" + VENDOR_ID + "/role")
                        .with(httpBasic("admin@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void vendorStatusUpdateRequiresStatus() throws Exception {
        mockMvc.perform(patch("/api/admin/vendors/" + VENDOR_ID + "/status")
                        .with(httpBasic("admin@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanUpdateVendorStatus() throws Exception {
        mockMvc.perform(patch("/api/admin/vendors/" + VENDOR_ID + "/status")
                        .with(httpBasic("admin@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());
    }

    // ---- orders --------------------------------------------------------------------

    @Test
    void customerCanPlaceValidOrder() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .with(httpBasic("customer@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":\"" + PRODUCT_ID
                                + "\",\"quantity\":1}]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void orderRequiresAtLeastOneItem() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .with(httpBasic("customer@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void vendorsCannotPlaceOrders() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .with(httpBasic("vendor@example.com", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":\"" + PRODUCT_ID
                                + "\",\"quantity\":1}]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void vendorsCanListTheirOrders() throws Exception {
        mockMvc.perform(get("/api/orders")
                        .with(httpBasic("vendor@example.com", PASSWORD)))
                .andExpect(status().isOk());
    }
}
