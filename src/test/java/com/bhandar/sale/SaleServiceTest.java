package com.bhandar.sale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.bhandar.product.Product;
import com.bhandar.product.ProductRepository;
import com.bhandar.user.Role;
import com.bhandar.user.SessionUser;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {
    @Mock
    private ProductRepository products;

    @Mock
    private JdbcTemplate jdbc;

    @InjectMocks
    private SaleService service;

    @Test
    void rejectsDuplicateLinesThatExceedAvailableStock() {
        var product = new Product(42L, "P-42", "Coffee", "Grocery", BigDecimal.ONE,
                BigDecimal.TEN, 5, 1, true, OffsetDateTime.now());
        when(products.lock(42L)).thenReturn(product);
        var request = new SaleRequest("Customer", null, List.of(
                new SaleRequest.Item(42L, 4),
                new SaleRequest.Item(42L, 4)), null, "CASH");

        var error = assertThrows(ResponseStatusException.class,
                () -> service.complete(request, new SessionUser(7L, "cashier", "Cashier", Role.CASHIER)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(products).lock(42L);
        verify(products, never()).changeQuantity(anyLong(), anyInt());
        verifyNoInteractions(jdbc);
    }

    @Test
    void storesNormalizedCustomerDetailsAndReturnsThemForReceipt() {
        var product = new Product(42L, "P-42", "Coffee", "Grocery", BigDecimal.ONE,
                BigDecimal.TEN, 5, 1, true, OffsetDateTime.now());
        when(products.lock(42L)).thenReturn(product);
        when(jdbc.query(anyString(), ArgumentMatchers.<RowMapper<BigDecimal>>any(), any(Object[].class)))
                .thenReturn(List.of());
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(123L);
        var request = new SaleRequest("  Amina Rahman  ", " +880 1712 345678 ",
                List.of(new SaleRequest.Item(42L, 1)), BigDecimal.TEN, "CASH");

        var result = service.complete(request, new SessionUser(7L, "cashier", "Cashier", Role.CASHIER));

        assertEquals("Amina Rahman", result.customerName());
        assertEquals("+880 1712 345678", result.customerPhone());

        var insertArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForObject(startsWith("INSERT INTO sales"), eq(Long.class), insertArguments.capture());
        assertEquals("Amina Rahman", insertArguments.getValue()[2]);
        assertEquals("+880 1712 345678", insertArguments.getValue()[3]);
    }
}
