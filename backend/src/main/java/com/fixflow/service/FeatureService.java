package com.fixflow.service;

import com.fixflow.common.BizException;
import com.fixflow.entity.TntPlan;
import com.fixflow.entity.TntTenant;
import com.fixflow.mapper.TntPlanMapper;
import com.fixflow.mapper.TntTenantMapper;
import com.fixflow.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 套餐功能授权校验：套餐 features 字段声明可用模块（逗号分隔）。
 */
@Service
@RequiredArgsConstructor
public class FeatureService {
    private final TntTenantMapper tenantMapper;
    private final TntPlanMapper planMapper;

    public Set<String> currentFeatures() {
        Long tenantId = TenantContext.get();
        if (tenantId == null || tenantId <= 0) {
            return Set.of("all");
        }
        TntTenant tenant = tenantMapper.selectById(tenantId);
        if (tenant == null || tenant.getPlanId() == null) {
            return Set.of();
        }
        TntPlan plan = planMapper.selectById(tenant.getPlanId());
        if (plan == null || plan.getFeatures() == null) {
            return Set.of();
        }
        return Arrays.stream(plan.getFeatures().split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public boolean hasFeature(String feature) {
        Set<String> features = currentFeatures();
        return features.contains("all") || features.contains(feature);
    }

    public void requireFeature(String feature, String featureName) {
        if (!hasFeature(feature)) {
            throw new BizException(403, "当前套餐未包含【" + featureName + "】功能，请联系平台升级套餐");
        }
    }
}
