package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.dto.request.AdminCreateUserRequest;
import com.stockflow.dto.request.AdminUpdateUserRequest;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.repository.RefreshTokenRepository;
import com.stockflow.repository.RoleRepository;
import com.stockflow.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class UserAdministrationServiceTests {
  private final UserRepository users = mock(UserRepository.class);
  private final RoleRepository roles = mock(RoleRepository.class);
  private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
  private final PasswordEncoder encoder = mock(PasswordEncoder.class);
  private final UserAdministrationService service =
      new UserAdministrationService(users, roles, tokens, encoder);

  @Test
  void createsUserWithNormalizedEmailEncodedPasswordAndRoles() {
    Role viewer = role(RoleName.VIEWER);
    when(roles.findByName(RoleName.VIEWER)).thenReturn(Optional.of(viewer));
    when(encoder.encode("Temporary123!")).thenReturn("encoded");
    when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

    var result =
        service.create(
            new AdminCreateUserRequest(
                " Ada ",
                " Lovelace ",
                " ADA@Example.COM ",
                "Temporary123!",
                Set.of(RoleName.VIEWER)));

    assertEquals("Ada", result.firstName());
    assertEquals("ada@example.com", result.email());
    ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
    verify(users).save(savedUser.capture());
    assertEquals("encoded", savedUser.getValue().getPasswordHash());
    assertEquals(Set.of("VIEWER"), Set.copyOf(result.roles()));
  }

  @Test
  void rejectsDuplicateEmailOnCreate() {
    when(users.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.create(
                new AdminCreateUserRequest(
                    "Ada",
                    "Lovelace",
                    "ada@example.com",
                    "Temporary123!",
                    Set.of(RoleName.VIEWER))));
    verify(users, never()).save(any());
  }

  @Test
  void preventsRemovingTheLastEnabledAdministrator() {
    User administrator = user(7L, role(RoleName.ADMIN));
    Role viewer = role(RoleName.VIEWER);
    when(users.findById(7L)).thenReturn(Optional.of(administrator));
    when(users.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(administrator));
    when(roles.findByName(RoleName.VIEWER)).thenReturn(Optional.of(viewer));
    when(users.countEnabledAdministrators()).thenReturn(1L);

    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.update(
                7L,
                99L,
                new AdminUpdateUserRequest(
                    "Admin", "User", "admin@example.com", Set.of(RoleName.VIEWER), true)));
  }

  @Test
  void resetPasswordRevokesExistingRefreshTokens() {
    User user = user(5L, role(RoleName.VIEWER));
    when(users.findById(5L)).thenReturn(Optional.of(user));
    when(encoder.encode("Replacement123!")).thenReturn("replacement-hash");

    service.resetPassword(5L, "Replacement123!");

    assertEquals("replacement-hash", user.getPasswordHash());
    verify(tokens).revokeAllForUser(eq(5L), any(Instant.class));
  }

  private Role role(RoleName name) {
    Role role = mock(Role.class);
    when(role.getName()).thenReturn(name);
    return role;
  }

  private User user(Long id, Role role) {
    User user = new User("Admin", "User", "admin@example.com", "old-hash");
    ReflectionTestUtils.setField(user, "id", id);
    user.getRoles().add(role);
    return user;
  }
}
