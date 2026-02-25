package com.springstarterkit.auth.init;

import com.springstarterkit.auth.entity.Permission;
import com.springstarterkit.auth.entity.Role;
import com.springstarterkit.auth.entity.User;
import com.springstarterkit.auth.enums.PermissionName;
import com.springstarterkit.auth.enums.RoleName;
import com.springstarterkit.auth.repository.PermissionRepository;
import com.springstarterkit.auth.repository.RoleRepository;
import com.springstarterkit.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Initializing default data...");

        // 1. Seed permissions
        Map<PermissionName, Permission> permissionMap = new HashMap<>();
        for (PermissionName permName : PermissionName.values()) {
            Permission permission = permissionRepository.findByName(permName)
                    .orElseGet(() -> {
                        Permission p = Permission.builder()
                                .name(permName)
                                .description(permName.name().replace("_", " ").toLowerCase())
                                .build();
                        return permissionRepository.save(p);
                    });
            permissionMap.put(permName, permission);
        }
        log.info("Permissions initialized: {}", permissionMap.size());

        // 2. Seed roles with permission mappings
        createRoleIfNotExists(RoleName.ROLE_USER, "Default user role",
                Set.of(PermissionName.READ_PRODUCTS), permissionMap);

        createRoleIfNotExists(RoleName.ROLE_MODERATOR, "Moderator role",
                Set.of(PermissionName.READ_PRODUCTS, PermissionName.WRITE_PRODUCTS,
                        PermissionName.READ_USERS), permissionMap);

        createRoleIfNotExists(RoleName.ROLE_ADMIN, "Administrator role",
                Set.of(PermissionName.values()), permissionMap);

        createRoleIfNotExists(RoleName.ROLE_SUPER_ADMIN, "Super administrator role",
                Set.of(PermissionName.values()), permissionMap);

        // 3. Create default admin user
        if (!userRepository.existsByEmail("admin@starterkit.com")) {
            Role superAdminRole = roleRepository.findByName(RoleName.ROLE_SUPER_ADMIN)
                    .orElseThrow();

            User admin = User.builder()
                    .username("admin")
                    .email("admin@starterkit.com")
                    .password(passwordEncoder.encode("Admin@123456"))
                    .firstName("System")
                    .lastName("Admin")
                    .enabled(true)
                    .emailVerified(true)
                    .roles(Set.of(superAdminRole))
                    .build();

            userRepository.save(admin);
            log.info("Default admin user created: admin@starterkit.com / Admin@123456");
        }

        log.info("Data initialization complete.");
    }

    private void createRoleIfNotExists(RoleName roleName, String description,
                                       Set<PermissionName> permissionNames,
                                       Map<PermissionName, Permission> permissionMap) {
        if (!roleRepository.existsByName(roleName)) {
            Set<Permission> permissions = permissionNames.stream()
                    .map(permissionMap::get)
                    .collect(Collectors.toSet());

            Role role = Role.builder()
                    .name(roleName)
                    .description(description)
                    .permissions(permissions)
                    .build();

            roleRepository.save(role);
            log.info("Role created: {} with {} permissions", roleName, permissions.size());
        }
    }
}
