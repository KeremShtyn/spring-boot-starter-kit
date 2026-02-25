package com.springstarterkit.auth.service;

import com.springstarterkit.auth.dto.request.ChangePasswordRequest;
import com.springstarterkit.auth.dto.request.UpdateProfileRequest;
import com.springstarterkit.auth.dto.response.UserResponse;
import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;

import java.util.Set;
import java.util.UUID;

public interface UserService {

    UserResponse getCurrentUserProfile();

    UserResponse updateProfile(UpdateProfileRequest request);

    void changePassword(ChangePasswordRequest request);

    void deleteCurrentUser();

    PagedResponse<UserResponse> getAllUsers(PaginationRequest paginationRequest);

    UserResponse getUserById(UUID id);

    UserResponse updateUserRoles(UUID id, Set<String> roleNames);

    void toggleAccountLock(UUID id, boolean locked);

    void deleteUser(UUID id);
}
