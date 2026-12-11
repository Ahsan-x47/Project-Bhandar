package com.bhandar.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.bhandar.user.Role;
import com.bhandar.user.SessionUser;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    void deniesCashiersAccessToRecentSalesAndSalesHistory() {
        when(session.getAttribute("bhandar.user"))
                .thenReturn(new SessionUser(7L, "cashier", "Cashier", Role.CASHIER));

        var recentSalesError = assertThrows(ResponseStatusException.class,
                () -> controller.recentSales(5, session));
        var historyError = assertThrows(ResponseStatusException.class,
                () -> controller.salesHistory(LocalDate.now(), LocalDate.now(), "", 0, 25, session));

        assertEquals(HttpStatus.FORBIDDEN, recentSalesError.getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, historyError.getStatusCode());
        verifyNoInteractions(jdbc);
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
