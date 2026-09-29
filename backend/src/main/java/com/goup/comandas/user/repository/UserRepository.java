package com.goup.comandas.user.repository;

import com.goup.comandas.user.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @EntityGraph(attributePaths = "tenant")
    List<User> findAllByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "tenant")
    Optional<User> findByIdAndTenant_Id(UUID id, UUID tenantId);

    boolean existsByTenant_IdAndEmailIgnoreCase(UUID tenantId, String email);

    boolean existsByTenant_IdAndEmailIgnoreCaseAndIdNot(UUID tenantId, String email, UUID id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    Page<User> findAllByTenant_Id(UUID tenantId, Pageable pageable);

    long countByTenant_IdAndRoleAndActiveTrue(UUID tenantId, com.goup.comandas.user.entity.UserRole role);

    Optional<User> findFirstByTenant_IdAndRoleOrderByCreatedAtAsc(UUID tenantId, com.goup.comandas.user.entity.UserRole role);

    Optional<User> findFirstByTenant_IdAndRoleAndActiveTrueOrderByCreatedAtAsc(UUID tenantId, com.goup.comandas.user.entity.UserRole role);

    @Modifying
    @Query("update User u set u.sessionVersion = u.sessionVersion + 1 where u.tenant.id = :tenantId")
    int invalidateSessionsForTenant(UUID tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id and u.tenant.id = :tenantId")
    Optional<User> findLockedByIdAndTenant_Id(UUID id, UUID tenantId);
}
