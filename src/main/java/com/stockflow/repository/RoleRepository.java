package com.stockflow.repository;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.entity.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for role data. */
public interface RoleRepository extends JpaRepository<Role, Long> {
  Optional<Role> findByName(RoleName name);
}
