package com.stockflow.controller;

import com.stockflow.dto.request.RequestMapRequest;
import com.stockflow.dto.response.RequestMapResponse;
import com.stockflow.service.RequestMapService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/access-rules")
@PreAuthorize("hasRole('ADMIN')")
public class RequestMapController {
    private final RequestMapService service;
    public RequestMapController(RequestMapService service) { this.service = service; }
    @GetMapping public List<RequestMapResponse> list() { return service.list(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public RequestMapResponse create(@Valid @RequestBody RequestMapRequest request) { return service.create(request); }
    @PutMapping("/{id}") public RequestMapResponse update(@PathVariable Long id, @Valid @RequestBody RequestMapRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { service.delete(id); }
}
