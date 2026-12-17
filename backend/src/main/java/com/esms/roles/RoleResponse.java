
package com.esms.roles;

import java.util.List;

public record RoleResponse(
        Long id,
        String code,
        String name,
        List<PermissionResponse> permissions
) {
    public record PermissionResponse(
            Long id,
            String code,
            String description
    ) {}
}