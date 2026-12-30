package com.fixflow.security;

import com.fixflow.common.BizException;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static LoginUser currentOrNull() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser user) {
            return user;
        }
        return null;
    }

    public static LoginUser current() {
        LoginUser user = currentOrNull();
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        return user;
    }

    public static Long userId() {
        return current().getUserId();
    }

    public static Long tenantId() {
        return current().getTenantId();
    }
}
