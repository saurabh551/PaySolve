package com.paysolve.dashboard;

import com.paysolve.dashboard.config.SecurityConfig;
import com.paysolve.dashboard.controller.AnalyticsController;
import com.paysolve.dashboard.controller.ChargebackController;
import com.paysolve.dashboard.controller.ReactiveTransactionController;
import com.paysolve.dashboard.controller.RefundController;
import com.paysolve.dashboard.controller.ReportController;
import com.paysolve.dashboard.controller.TransactionController;
import com.paysolve.dashboard.entity.Transaction;
import com.paysolve.dashboard.repository.TransactionRepository;
import com.paysolve.dashboard.service.AnalyticsService;
import com.paysolve.dashboard.service.AuditService;
import com.paysolve.dashboard.service.ChargebackService;
import com.paysolve.dashboard.service.RefundService;
import com.paysolve.dashboard.service.ReportService;
import com.paysolve.dashboard.service.TransactionService;
import com.paysolve.dashboard.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        RefundController.class,
        TransactionController.class,
        ReactiveTransactionController.class,
        ReportController.class,
        AnalyticsController.class,
        ChargebackController.class
})
@Import(SecurityConfig.class)
@ParameterizedClass(name = "{0}")
@CsvSource({
        "NO_TOKEN,   401, 401",
        "AGENT,      200, 403",
        "SUPERVISOR, 200, 200",
        "ADMIN,      200, 200"
})
class RoleAccessTest {

    @Parameter(0)
    String role;

    @Parameter(1)
    int transactionStatus;

    @Parameter(2)
    int restrictedStatus;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    RefundService refundService;

    @MockitoBean
    AuditService auditService;

    @MockitoBean
    TransactionService transactionService;

    @MockitoBean
    TransactionRepository transactionRepository;

    @MockitoBean
    ReportService reportService;

    @MockitoBean
    AnalyticsService analyticsService;

    @MockitoBean
    ChargebackService chargebackService;

    private MockHttpServletRequestBuilder asCaller(MockHttpServletRequestBuilder request) {
        if ("NO_TOKEN".equals(role)) {
            return request;
        }

        // Use the dashboard's token format so the test also exercises JWT role mapping.
        String token = JwtUtil.generateToken("test-user", role);
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    @Test
    void refundAccessDependsOnRole() throws Exception {
        mockMvc.perform(asCaller(post("/refunds/1")))
                .andExpect(status().is(restrictedStatus));

        if (restrictedStatus == 200) {
            verify(refundService).createRefund(1L);
        } else {
            verifyNoInteractions(refundService);
        }
    }

    @ParameterizedTest(name = "GET {0}")
    @ValueSource(strings = {
            "/reports/daily",
            "/reports/weekly",
            "/reports/monthly",
            "/analytics/summary",
            "/chargebacks"
    })
    void supervisorAndAdminCanAccessRestrictedData(String path) throws Exception {
        mockMvc.perform(asCaller(get(path)))
                .andExpect(status().is(restrictedStatus));

        if (restrictedStatus != 200) {
            verifyNoInteractions(reportService, analyticsService, chargebackService);
        }
    }

    @ParameterizedTest(name = "GET {0}")
    @ValueSource(strings = {
            "/transactions",
            "/transactions/1",
            "/transactions?status=SUCCESS"
    })
    void allAuthenticatedRolesCanReadTransactions(String path) throws Exception {
        mockMvc.perform(asCaller(get(path)))
                .andExpect(status().is(transactionStatus));
    }

    @Test
    void allAuthenticatedRolesCanStreamTransactions() throws Exception {
        String path = "/reactive/transactions/stream";
        if (transactionStatus == 401) {
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
            verifyNoInteractions(transactionRepository);
            return;
        }

        when(transactionRepository.findAll()).thenReturn(List.of(new Transaction()));
        MvcResult result = mockMvc.perform(asCaller(get(path)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk());
    }
}
