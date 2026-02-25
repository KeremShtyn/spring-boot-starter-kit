package com.springstarterkit.auth.repository;

import com.springstarterkit.auth.entity.Permission;
import com.springstarterkit.auth.enums.PermissionName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByName(PermissionName name);

    boolean existsByName(PermissionName name);
}
