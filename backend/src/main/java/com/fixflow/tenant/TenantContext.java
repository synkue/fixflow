package com.fixflow.tenant;

import java.util.function.Supplier;

/**
 * 租户上下文：tenantId 仅来源于可信的认证上下文（JWT）或系统内部解析的租户标识，
 * 绝不接受前端直接传入的 tenant_id。
 */
public final class TenantContext {
    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        HOLDER.set(tenantId);
    }

    public static Long get() {
        return HOLDER.get();
    }

    public static long requireTenantId() {
        Long id = HOLDER.get();
        if (id == null || id <= 0) {
            throw new IllegalStateException("缺少租户上下文");
        }
        return id;
    }

    public static void clear() {
        HOLDER.remove();
    }

    /** 在指定租户上下文中执行，执行结束后恢复原上下文。 */
    public static <T> T callWith(Long tenantId, Supplier<T> supplier) {
        Long previous = HOLDER.get();
        try {
            HOLDER.set(tenantId);
            return supplier.get();
        } finally {
            if (previous == null) {
                HOLDER.remove();
            } else {
                HOLDER.set(previous);
            }
        }
    }

    public static void runWith(Long tenantId, Runnable runnable) {
        callWith(tenantId, () -> {
            runnable.run();
            return null;
        });
    }
}
