package com.stockflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.exception.ApiError;
import com.stockflow.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Configures rest access denied handler application behavior.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {
    private static final Logger log = LoggerFactory.getLogger(RestAccessDeniedHandler.class);

    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Writes the JSON response used when an authenticated request is forbidden.
     *
     * @param request   validated request payload
     * @param response  response used by the operation
     * @param exception exception used by the operation
     * @throws IOException if the operation cannot be completed
     */
    @Override
    public void handle(
            HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        log.warn("Authorization denied method={} path={}", request.getMethod(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiError.of(
                        403,
                        "Forbidden",
                        ErrorCode.ACCESS_DENIED,
                        "You do not have permission for this operation",
                        request.getRequestURI()));
    }
}
