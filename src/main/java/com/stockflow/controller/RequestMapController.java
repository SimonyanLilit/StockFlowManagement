package com.stockflow.controller;

import com.stockflow.dto.request.RequestMapRequest;
import com.stockflow.dto.response.RequestMapResponse;
import com.stockflow.service.RequestMapService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes HTTP endpoints for request map operations.
 */
@RestController
@RequestMapping("/api/v1/admin/access-rules")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration")
@SecurityRequirement(name = "bearerAuth")
public class RequestMapController {
    private final RequestMapService service;

    public RequestMapController(RequestMapService service) {
        this.service = service;
    }

    /**
     * Returns the requested records.
     *
     * @return result produced by the operation
     */
    @GetMapping
    public List<RequestMapResponse> list() {
        return service.list();
    }

    /**
     * Creates a new record after validation.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestMapResponse create(@Valid @RequestBody RequestMapRequest request) {
        return service.create(request);
    }

    /**
     * Updates the identified record after validation.
     *
     * @param id      identifier of the requested record
     * @param request validated request payload
     * @return result produced by the operation
     */
    @PutMapping("/{id}")
    public RequestMapResponse update(
            @PathVariable Long id, @Valid @RequestBody RequestMapRequest request) {
        return service.update(id, request);
    }

    /**
     * Deletes the identified record after enforcing business safeguards.
     *
     * @param id identifier of the requested record
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
