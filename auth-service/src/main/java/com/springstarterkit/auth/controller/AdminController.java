package com.springstarterkit.auth.controller;

import com.springstarterkit.auth.dto.response.UserResponse;
import com.springstarterkit.auth.service.UserService;
import com.springstarterkit.common.audit.AuditLog;
import com.springstarterkit.common.audit.AuditLogService;
import com.springstarterkit.common.dto.ApiResponse;
import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
@Tag(name = "Admin", description = "Administrative user management")
public class AdminController {

    private final UserService userService;
    private final AuditLogService auditLogService;

    @GetMapping("/users")
    @Operation(summary = "List all users (paginated)")
    public ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> getAllUsers(
            @Valid PaginationRequest paginationRequest) {
        PagedResponse<UserResponse> users = userService.getAllUsers(paginationRequest);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable UUID id) {
        UserResponse user = userService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @PutMapping("/users/{id}/roles")
    @Operation(summary = "Update user roles")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserRoles(
            @PathVariable UUID id,
            @RequestBody Set<String> roleNames) {
        UserResponse user = userService.updateUserRoles(id, roleNames);
        return ResponseEntity.ok(ApiResponse.success("User roles updated", user));
    }

    @PutMapping("/users/{id}/lock")
    @Operation(summary = "Lock/unlock user account")
    public ResponseEntity<ApiResponse<Void>> toggleAccountLock(
            @PathVariable UUID id,
            @RequestParam boolean locked) {
        userService.toggleAccountLock(id, locked);
        String message = locked ? "Account locked" : "Account unlocked";
        return ResponseEntity.ok(ApiResponse.success(message, null));
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete a user")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable UUID id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.success("User deleted", null));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Get audit logs (paginated)")
    @PreAuthorize("hasAuthority('VIEW_AUDIT_LOGS')")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLog>>> getAuditLogs(
            @Valid PaginationRequest paginationRequest) {
        PagedResponse<AuditLog> logs = auditLogService.getAuditLogs(paginationRequest);
        return ResponseEntity.ok(ApiResponse.success(logs));
    }
}
