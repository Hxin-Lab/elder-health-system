package com.elder.health.security;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserPrincipal {
    private Long userId;
    private String phone;
    private String role;

    public boolean isSuperAdmin() {
        return "SUPER_ADMIN".equals(this.role);
    }
}
