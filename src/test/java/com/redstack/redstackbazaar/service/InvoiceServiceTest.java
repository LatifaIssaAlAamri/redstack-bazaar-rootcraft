package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.InvoiceResponse;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.CustomerOrder;
import com.redstack.redstackbazaar.model.Invoice;
import com.redstack.redstackbazaar.model.OrderItem;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.repository.InvoiceRepository;
import com.redstack.redstackbazaar.rule.CategoryRule;
import com.redstack.redstackbazaar.rule.CategoryRuleRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvoiceServiceTest {

    private InvoiceRepository invoiceRepository;
    private InvoiceNumberGenerator numberGenerator;
    private InvoiceFileWriter fileWriter;
    private CategoryRuleRegistry rules;
    private InvoiceService service;

    private AppUser customer;
    private AppUser otherCustomer;
    private AppUser admin;

    @BeforeEach
    void setUp() {
        invoiceRepository = mock(InvoiceRepository.class);
        numberGenerator = mock(InvoiceNumberGenerator.class);
        fileWriter = mock(InvoiceFileWriter.class);
        rules = mock(CategoryRuleRegistry.class);
        service = new InvoiceService(invoiceRepository, numberGenerator, fileWriter, rules);

        customer = user("Customer", "customer@example.com", Role.CUSTOMER);
        otherCustomer = user("Other", "other@example.com", Role.CUSTOMER);
        admin = user("Admin", "admin@example.com", Role.ADMIN);
    }

    @Test
    void customerOnlySeesOwnInvoices() {
        Invoice own = invoice(order(customer), "INV-2026-000001");
        when(invoiceRepository.findByCustomerId(customer.getId())).thenReturn(List.of(own));

        List<InvoiceResponse> invoices = service.getInvoices(customer);

        assertEquals(1, invoices.size());
        assertEquals("INV-2026-000001", invoices.get(0).invoiceNumber);
        verify(invoiceRepository).findByCustomerId(customer.getId());
    }

    @Test
    void adminSeesEveryInvoice() {
        when(invoiceRepository.findAll()).thenReturn(List.of(
                invoice(order(customer), "INV-2026-000001"),
                invoice(order(otherCustomer), "INV-2026-000002")));

        assertEquals(2, service.getInvoices(admin).size());
        verify(invoiceRepository).findAll();
    }

    @Test
    void staffAndVendorCannotListInvoices() {
        AppUser staff = user("Staff", "staff@example.com", Role.STAFF);
        AppUser vendor = user("Vendor", "vendor@example.com", Role.VENDOR);

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.getInvoices(staff)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.getInvoices(vendor)).getStatusCode());
    }

    @Test
    void customerCannotOpenSomeoneElsesInvoice() {
        Invoice invoice = invoice(order(otherCustomer), "INV-2026-000003");
        when(invoiceRepository.findById(invoice.getId())).thenReturn(Optional.of(invoice));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.getInvoice(invoice.getId(), customer));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void customerCanOpenOwnInvoice() {
        Invoice invoice = invoice(order(customer), "INV-2026-000004");
        when(invoiceRepository.findById(invoice.getId())).thenReturn(Optional.of(invoice));

        InvoiceResponse response = service.getInvoice(invoice.getId(), customer);

        assertEquals("INV-2026-000004", response.invoiceNumber);
        assertEquals(invoice.getOrder().getId(), response.orderId);
    }

    @Test
    void adminCanOpenAnyInvoice() {
        Invoice invoice = invoice(order(otherCustomer), "INV-2026-000005");
        when(invoiceRepository.findById(invoice.getId())).thenReturn(Optional.of(invoice));

        assertNotNull(service.getInvoice(invoice.getId(), admin));
    }

    @Test
    void missingInvoiceReturns404() {
        UUID missing = UUID.randomUUID();
        when(invoiceRepository.findById(missing)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.getInvoice(missing, admin)).getStatusCode());
    }

    @Test
    void missingInvoiceForOrderReturns404() {
        UUID missing = UUID.randomUUID();
        when(invoiceRepository.findByOrderId(missing)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.getInvoiceByOrder(missing, admin)).getStatusCode());
    }

    @Test
    void invoiceIsBuiltFromOrderLinesAndCategoryFees() {
        CategoryRule rule = mock(CategoryRule.class);
        when(rule.calculateFee(any())).thenReturn(new BigDecimal("1.000"));
        when(rules.getRule(Category.TOYS)).thenReturn(rule);

        Product product = new Product();
        product.setName("Doll");
        product.setPrice(new BigDecimal("10.000"));
        product.setCategory(Category.TOYS);
        CustomerOrder order = order(customer);
        order.addItem(new OrderItem(product, 2));

        when(numberGenerator.generate()).thenReturn("INV-2026-000099");
        Path file = Path.of("invoices", "INV-2026-000099.txt");
        when(fileWriter.write(any())).thenReturn(file);
        when(invoiceRepository.saveAndFlush(any(Invoice.class)))
                .thenAnswer(i -> i.getArgument(0));

        Invoice invoice = service.createFor(order);

        assertEquals(new BigDecimal("20.000"), invoice.getSubtotal());
        assertEquals(new BigDecimal("1.000"), invoice.getFees());
        assertEquals(new BigDecimal("1.050"), invoice.getVat());
        assertEquals(new BigDecimal("22.050"), invoice.getTotal());
        assertEquals("INV-2026-000099", invoice.getInvoiceNumber());
        assertEquals(file.toString(), invoice.getFilePath());
        assertEquals(order, invoice.getOrder());
        verify(invoiceRepository, times(2)).saveAndFlush(invoice);
    }

    private AppUser user(String name, String email, Role role) {
        AppUser user = new AppUser(name, email, "hash", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private CustomerOrder order(AppUser customer) {
        CustomerOrder order = new CustomerOrder(customer);
        ReflectionTestUtils.setField(order, "id", UUID.randomUUID());
        return order;
    }

    private Invoice invoice(CustomerOrder order, String number) {
        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber(number)
                .subtotal(new BigDecimal("10.000"))
                .fees(BigDecimal.ZERO)
                .build();
        invoice.setOrder(order);
        ReflectionTestUtils.setField(invoice, "id", UUID.randomUUID());
        return invoice;
    }
}
