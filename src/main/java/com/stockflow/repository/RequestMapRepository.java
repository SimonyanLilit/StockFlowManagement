package com.stockflow.repository;

import com.stockflow.entity.RequestMap;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for request map data. */
public interface RequestMapRepository extends JpaRepository<RequestMap, Long> {
  List<RequestMap> findAllByOrderByPriorityAscIdAsc();

  List<RequestMap> findByEnabledTrueOrderByPriorityAscIdAsc();

  boolean existsByNameIgnoreCase(String name);

  Optional<RequestMap> findByNameIgnoreCase(String name);
}
