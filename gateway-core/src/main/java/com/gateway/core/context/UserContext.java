package com.gateway.core.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserContext {

    private Long userId;

    private String username;

    private List<String> roles;

    private String token;

    public boolean hasRole(String role) {
        if (roles == null || roles.isEmpty()) {
            return false;
        }
        return roles.contains(role);
    }

    public boolean hasAnyRole(List<String> requiredRoles) {
        if (roles == null || roles.isEmpty() || requiredRoles == null || requiredRoles.isEmpty()) {
            return false;
        }
        for (String role : requiredRoles) {
            if (roles.contains(role)) {
                return true;
            }
        }
        return false;
    }
}
