package com.stockflow.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestLoggingFilterTests {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    void preservesValidRequestIdAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/reports/dashboard");
        request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "trace-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> assertEquals("trace-123", MDC.get("requestId"));

        filter.doFilter(request, response, chain);

        assertEquals("trace-123", response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER));
        assertNull(MDC.get("requestId"));
    }

    @Test
    void replacesUnsafeRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/reports/dashboard");
        request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "bad request id");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        String generated = response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER);
        assertNotNull(generated);
        assertNotEquals("bad request id", generated);
        assertNull(MDC.get("requestId"));
    }
}
