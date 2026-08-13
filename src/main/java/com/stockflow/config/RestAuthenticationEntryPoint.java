package com.stockflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.exception.ApiError;
import com.stockflow.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Configures rest authentication entry point application behavior.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Writes the JSON response used when authentication is required.
     *
     * @param request   validated request payload
     * @param response  response used by the operation
     * @param exception exception used by the operation
     * @throws IOException if the operation cannot be completed
     */
    @Override
    public void commence(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiError.of(
                        401,
                        "Unauthorized",
                        ErrorCode.AUTHENTICATION_REQUIRED,
                        "Authentication is required",
                        request.getRequestURI()));
    }
}
