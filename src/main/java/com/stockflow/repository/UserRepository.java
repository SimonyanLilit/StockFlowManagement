package com.stockflow.repository;

import com.stockflow.entity.User;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import com.stockflow.domain.enums.RoleName;

/**
 * Provides persistence operations for user data.
 */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query(
            """
                    select distinct user from User user
                    where :query = ''
                       or lower(user.firstName) like lower(concat('%', :query, '%'))
                       or lower(user.lastName) like lower(concat('%', :query, '%'))
                       or lower(user.email) like lower(concat('%', :query, '%'))
                    """)
    Page<User> search(@Param("query") String query, Pageable pageable);

    @Query(
            "select count(distinct user) from User user join user.roles role where user.enabled = true"
                    + " and role.name = com.stockflow.domain.enums.RoleName.ADMIN")
    long countEnabledAdministrators();

    @Query("select distinct user from User user join user.roles role where user.enabled=true and role.name in :roles")
    List<User> findEnabledByAnyRole(@Param("roles") java.util.Collection<RoleName> roles);
}
