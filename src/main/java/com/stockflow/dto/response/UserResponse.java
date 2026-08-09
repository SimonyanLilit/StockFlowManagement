package com.stockflow.dto.response;

import com.stockflow.entity.User;
import java.time.Instant;
import java.util.List;

/** Represents user data returned by the API. */
public record UserResponse(
    Long id,
    String firstName,
    String lastName,
    String email,
    List<String> roles,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt) {
  /** Maps a user and assigned roles to its API representation. */
  public static UserResponse from(User user) {
    return new UserResponse(
        user.getId(),
        user.getFirstName(),
        user.getLastName(),
        user.getEmail(),
        user.getRoles().stream().map(role -> role.getName().name()).sorted().toList(),
        user.isEnabled(),
        user.getCreatedAt(),
        user.getUpdatedAt());
  }
}
