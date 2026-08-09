package com.stockflow.dto.response;

import com.stockflow.entity.RequestMap;
import java.util.List;

/** Represents request map data returned by the API. */
public record RequestMapResponse(
    Long id,
    String name,
    String pathPattern,
    String httpMethod,
    int priority,
    boolean enabled,
    List<String> roles) {
  /** Maps a request-access rule to its API representation. */
  public static RequestMapResponse from(RequestMap map) {
    return new RequestMapResponse(
        map.getId(),
        map.getName(),
        map.getPathPattern(),
        map.getHttpMethod(),
        map.getPriority(),
        map.isEnabled(),
        map.getRoles().stream().map(role -> role.getName().name()).sorted().toList());
  }
}
