package com.bhandar.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.bhandar.user.Role;
import com.bhandar.user.SessionUser;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {
    @Mock
    private JdbcTemplate jdbc;

    @Mock
    private HttpSession session;

    private ReportController controller;

    @BeforeEach
    void setUp() {
        controller = new ReportController(jdbc);
    }

    @Test
    void deniesCashiersAccessToRecentSales() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(7L, "cashier", "Cashier", Role.CASHIER));

        var recentSalesError = assertThrows(ResponseStatusException.class,
                () -> controller.recentSales(5, session));

        assertEquals(HttpStatus.FORBIDDEN, recentSalesError.getStatusCode());
        verifyNoInteractions(jdbc);
    }

    @Test
    void limitsCashierDashboardMetricsToTheirOwnSales() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(7L, "cashier", "Cashier", Role.CASHIER));
        when(jdbc.queryForMap(anyString(), any(Object[].class))).thenReturn(Map.of("total_sales", 25));
        when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of());
        var from = LocalDate.now().minusDays(6);
        var to = LocalDate.now();

        controller.summary(to, to, session);
        controller.salesSeries(from, to, session);

        var summaryArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForMap(contains("s.cashier_id = ?"), summaryArguments.capture());
        assertEquals(Boolean.TRUE, summaryArguments.getValue()[2]);
        assertEquals(7L, summaryArguments.getValue()[3]);
        var seriesArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForList(contains("cashier_id = ?"), seriesArguments.capture());
        assertEquals(Boolean.TRUE, seriesArguments.getValue()[2]);
        assertEquals(7L, seriesArguments.getValue()[3]);
    }

    @Test
    void keepsManagerDashboardMetricsUnrestricted() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(8L, "manager", "Manager", Role.MANAGER));
        when(jdbc.queryForMap(anyString(), any(Object[].class))).thenReturn(Map.of("total_sales", 25));
        when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of());
        var from = LocalDate.now().minusDays(6);
        var to = LocalDate.now();

        controller.summary(to, to, session);
        controller.salesSeries(from, to, session);

        var summaryArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForMap(contains("s.cashier_id = ?"), summaryArguments.capture());
        assertEquals(Boolean.FALSE, summaryArguments.getValue()[2]);
        assertEquals(8L, summaryArguments.getValue()[3]);
        var seriesArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForList(contains("cashier_id = ?"), seriesArguments.capture());
        assertEquals(Boolean.FALSE, seriesArguments.getValue()[2]);
        assertEquals(8L, seriesArguments.getValue()[3]);
    }

    @Test
    void limitsCashierSalesHistoryQueriesToTheirOwnSales() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(7L, "cashier", "Cashier", Role.CASHIER));
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(0L);
        when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of());
        var today = LocalDate.now();

        var result = controller.salesHistory(today, today, "", 0, 25, session);

        assertEquals(0L, result.total());
        var countArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForObject(contains("s.cashier_id = ?"), eq(Long.class), countArguments.capture());
        assertEquals(Boolean.TRUE, countArguments.getValue()[6]);
        assertEquals(7L, countArguments.getValue()[7]);
        var itemArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForList(contains("s.cashier_id = ?"), itemArguments.capture());
        assertEquals(Boolean.TRUE, itemArguments.getValue()[6]);
        assertEquals(7L, itemArguments.getValue()[7]);
    }

    @Test
    void keepsManagerSalesHistoryUnrestricted() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(8L, "manager", "Manager", Role.MANAGER));
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(0L);
        when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of());
        var today = LocalDate.now();

        controller.salesHistory(today, today, "", 0, 25, session);

        var countArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).queryForObject(contains("s.cashier_id = ?"), eq(Long.class), countArguments.capture());
        assertEquals(Boolean.FALSE, countArguments.getValue()[6]);
        assertEquals(8L, countArguments.getValue()[7]);
    }

    @Test
    void rejectsSalesHistoryDateRangesInReverseOrder() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(8L, "manager", "Manager", Role.MANAGER));
        var today = LocalDate.now();

        var error = assertThrows(ResponseStatusException.class,
                () -> controller.salesHistory(today, today.minusDays(1), "", 0, 25, session));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsInvalidSalesHistoryPaginationAndLongSearchTerms() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(8L, "manager", "Manager", Role.MANAGER));
        var today = LocalDate.now();

        var pageError = assertThrows(ResponseStatusException.class,
                () -> controller.salesHistory(today, today, "", 0, 101, session));
        var searchError = assertThrows(ResponseStatusException.class,
                () -> controller.salesHistory(today, today, "x".repeat(101), 0, 25, session));

        assertEquals(HttpStatus.BAD_REQUEST, pageError.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, searchError.getStatusCode());
        verifyNoInteractions(jdbc);
    }
}
