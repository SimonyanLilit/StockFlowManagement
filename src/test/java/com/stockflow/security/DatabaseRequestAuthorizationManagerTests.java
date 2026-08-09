package com.stockflow.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.entity.*;
import com.stockflow.repository.RequestMapRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

class DatabaseRequestAuthorizationManagerTests {
  private final RequestMapRepository repository = mock(RequestMapRepository.class);
  private final DatabaseRequestAuthorizationManager manager =
      new DatabaseRequestAuthorizationManager(repository, java.time.Duration.ofSeconds(30));

  @Test
  void grantsMatchingMethodAndRole() {
    RequestMap viewerRule = rule("/api/v1/products/**", "GET", RoleName.VIEWER);
    when(repository.findByEnabledTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(viewerRule));
    var authentication = new TestingAuthenticationToken("user", null, "ROLE_VIEWER");
    var request = new MockHttpServletRequest("GET", "/api/v1/products/10");
    assertTrue(
        manager.check(() -> authentication, new RequestAuthorizationContext(request)).isGranted());
  }

  @Test
  void deniesWrongRoleAndUnmatchedRequests() {
    RequestMap adminRule = rule("/api/v1/admin/**", null, RoleName.ADMIN);
    when(repository.findByEnabledTrueOrderByPriorityAscIdAsc()).thenReturn(List.of(adminRule));
    var authentication = new TestingAuthenticationToken("user", null, "ROLE_VIEWER");
    assertFalse(
        manager
            .check(
                () -> authentication,
                new RequestAuthorizationContext(
                    new MockHttpServletRequest("GET", "/api/v1/admin/users")))
            .isGranted());
    assertFalse(
        manager
            .check(
                () -> authentication,
                new RequestAuthorizationContext(
                    new MockHttpServletRequest("GET", "/api/v1/unknown")))
            .isGranted());
  }

  @Test
  void firstMatchingRuleWins() {
    RequestMap adminFirst = rule("/api/v1/reports/**", "GET", RoleName.ADMIN);
    RequestMap viewerSecond = rule("/api/v1/reports/**", "GET", RoleName.VIEWER);
    when(repository.findByEnabledTrueOrderByPriorityAscIdAsc())
        .thenReturn(List.of(adminFirst, viewerSecond));
    var viewer = new TestingAuthenticationToken("user", null, "ROLE_VIEWER");
    assertFalse(
        manager
            .check(
                () -> viewer,
                new RequestAuthorizationContext(
                    new MockHttpServletRequest("GET", "/api/v1/reports/monthly")))
            .isGranted());
  }

  private RequestMap rule(String path, String method, RoleName roleName) {
    RequestMap map = new RequestMap("Rule", path, method, 10, true);
    Role role = mock(Role.class);
    when(role.getName()).thenReturn(roleName);
    map.getRoles().add(role);
    return map;
  }
}
