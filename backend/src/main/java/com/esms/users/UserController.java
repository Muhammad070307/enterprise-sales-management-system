
package com.esms.users;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('users.view')")
    public ApiResponse<List<UserResponse>> getAllUsers() {
        return ApiResponse.success(
                "Users retrieved successfully.",
                userService.getAllUsers()
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('users.view')")
    public ApiResponse<UserResponse> getUserById(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "User retrieved successfully.",
                userService.getUserById(id)
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('users.create')")
    public ApiResponse<UserResponse> createUser(
            @Valid @RequestBody UserCreateRequest request
    ) {
        return ApiResponse.success(
                "User account created successfully.",
                userService.createUser(request)
        );
    }
}
