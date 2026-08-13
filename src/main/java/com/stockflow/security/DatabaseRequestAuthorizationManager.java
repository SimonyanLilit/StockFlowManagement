package com.stockflow.security;

import com.stockflow.repository.RequestMapRepository;

import java.time.*;
import java.util.*;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authorization.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

/**
 * Defines the database request authorization manager application contract.
 */
@Component
public class DatabaseRequestAuthorizationManager
        implements AuthorizationManager<RequestAuthorizationContext> {
    private final RequestMapRepository repository;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private volatile List<Rule> cachedRules = List.of();
    private volatile Instant cacheExpiresAt = Instant.EPOCH;
    private final Duration cacheTtl;

    public DatabaseRequestAuthorizationManager(
            RequestMapRepository repository,
            @Value("${stockflow.authorization.request-map-cache-ttl}") Duration cacheTtl) {
        this.repository = repository;
        this.cacheTtl = cacheTtl;
    }

    /**
     * Evaluates the request against the first matching database access rule.
     *
     * @param authentication authentication used by the operation
     * @param context        context used by the operation
     * @return result produced by the operation
     */
    @Override
    public AuthorizationDecision check(
            Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        String path = context.getRequest().getRequestURI();
        String method = context.getRequest().getMethod();
        Authentication current = authentication.get();
        for (Rule rule : rules()) {
            if ((rule.method() == null || rule.method().equals(method))
                    && pathMatcher.match(rule.pattern(), path)) {
                boolean granted =
                        current != null
                                && current.isAuthenticated()
                                && current.getAuthorities().stream()
                                .anyMatch(authority -> rule.authorities().contains(authority.getAuthority()));
                return new AuthorizationDecision(granted);
            }
        }
        return new AuthorizationDecision(false);
    }

    /**
     * Invalidates the cached request-access rules.
     */
    public synchronized void invalidate() {
        cacheExpiresAt = Instant.EPOCH;
        cachedRules = List.of();
    }

    private List<Rule> rules() {
        Instant now = Instant.now();
        if (cacheExpiresAt.isAfter(now)) return cachedRules;
        synchronized (this) {
            if (cacheExpiresAt.isAfter(now)) return cachedRules;
            cachedRules =
                    repository.findByEnabledTrueOrderByPriorityAscIdAsc().stream()
                            .map(
                                    map ->
                                            new Rule(
                                                    map.getPathPattern(),
                                                    map.getHttpMethod(),
                                                    map.getRoles().stream()
                                                            .map(role -> "ROLE_" + role.getName().name())
                                                            .collect(java.util.stream.Collectors.toUnmodifiableSet())))
                            .toList();
            cacheExpiresAt = now.plus(cacheTtl);
            return cachedRules;
        }
    }

    private record Rule(String pattern, String method, Set<String> authorities) {
    }
}
