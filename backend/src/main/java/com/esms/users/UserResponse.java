
package com.esms.users;

import java.util.List;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        boolean enabled,
        List<String> roles
) {
}
