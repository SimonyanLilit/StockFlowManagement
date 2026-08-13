package com.stockflow.service;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.dto.request.RequestMapRequest;
import com.stockflow.dto.response.RequestMapResponse;
import com.stockflow.entity.*;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.*;
import com.stockflow.security.DatabaseRequestAuthorizationManager;

import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates request map business operations and transactional rules.
 */
@Service
public class RequestMapService {
    private final RequestMapRepository maps;
    private final RoleRepository roles;
    private final DatabaseRequestAuthorizationManager authorizationManager;

    public RequestMapService(
            RequestMapRepository maps,
            RoleRepository roles,
            DatabaseRequestAuthorizationManager authorizationManager) {
        this.maps = maps;
        this.roles = roles;
        this.authorizationManager = authorizationManager;
    }

    /**
     * Returns the requested records.
     *
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public List<RequestMapResponse> list() {
        return maps.findAllByOrderByPriorityAscIdAsc().stream().map(RequestMapResponse::from).toList();
    }

    /**
     * Creates a new record after validation.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public RequestMapResponse create(RequestMapRequest request) {
        if (maps.existsByNameIgnoreCase(request.name().trim()))
            throw new ConflictException(
                    ErrorCode.ACCESS_RULE_ALREADY_EXISTS, "An access rule with this name already exists");
        RequestMap map =
                new RequestMap(
                        request.name().trim(),
                        request.pathPattern().trim(),
                        normalizeMethod(request.httpMethod()),
                        request.priority(),
                        request.enabled());
        map.getRoles().addAll(resolveRoles(request.roles()));
        RequestMapResponse response = RequestMapResponse.from(maps.save(map));
        authorizationManager.invalidate();
        return response;
    }

    /**
     * Updates the identified record after validation.
     *
     * @param id      identifier of the requested record
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public RequestMapResponse update(Long id, RequestMapRequest request) {
        RequestMap map = requireMap(id);
        maps.findByNameIgnoreCase(request.name().trim())
                .filter(found -> !found.getId().equals(id))
                .ifPresent(
                        found -> {
                            throw new ConflictException(
                                    ErrorCode.ACCESS_RULE_ALREADY_EXISTS,
                                    "An access rule with this name already exists");
                        });
        map.update(
                request.name().trim(),
                request.pathPattern().trim(),
                normalizeMethod(request.httpMethod()),
                request.priority(),
                request.enabled());
        map.getRoles().clear();
        map.getRoles().addAll(resolveRoles(request.roles()));
        authorizationManager.invalidate();
        return RequestMapResponse.from(map);
    }

    /**
     * Deletes the identified record after enforcing business safeguards.
     *
     * @param id identifier of the requested record
     */
    @Transactional
    public void delete(Long id) {
        maps.delete(requireMap(id));
        authorizationManager.invalidate();
    }

    private RequestMap requireMap(Long id) {
        return maps.findById(id)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        ErrorCode.ACCESS_RULE_NOT_FOUND, "Access rule not found"));
    }

    private Set<Role> resolveRoles(Set<RoleName> names) {
        return names.stream()
                .map(
                        name ->
                                roles
                                        .findByName(name)
                                        .orElseThrow(
                                                () ->
                                                        new ResourceNotFoundException(
                                                                ErrorCode.ROLE_NOT_FOUND, "Role not found: " + name)))
                .collect(Collectors.toSet());
    }

    private String normalizeMethod(String method) {
        return method == null || method.isBlank() ? null : method.toUpperCase(Locale.ROOT);
    }
}
