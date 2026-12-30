package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.dto.PlanDTO;
import com.fixflow.dto.RenewDTO;
import com.fixflow.dto.TenantCreateDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.service.BizNoService;
import com.fixflow.service.PlatformService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PlatformServiceImpl implements PlatformService {
    private final TntTenantMapper tenantMapper;
    private final TntPlanMapper planMapper;
    private final TntSubscriptionMapper subscriptionMapper;
    private final TntOrderMapper orderMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final BizNoService bizNoService;
    private final StringRedisTemplate redisTemplate;

    private static final Set<String> SKILL_PATH_SUPERVISOR = Set.of("/dashboard", "/customer", "/device", "/work-order", "/dispatch",
            "/service", "/inventory", "/contract", "/aftersale", "/ai", "/notification", "/analysis");
    private static final Set<String> SKILL_PERM_SUPERVISOR = Set.of("cus:customer:create", "cus:customer:edit", "cus:customer:import",
            "cus:customer:export", "cus:customer:merge", "ast:device:create", "ast:device:edit", "ast:device:delete",
            "wko:order:create", "wko:order:edit", "wko:order:assign", "wko:order:reassign", "wko:order:cancel", "wko:order:reopen",
            "wko:order:close", "dsp:dispatch:manual", "dsp:schedule:manage", "dsp:profile:manage", "srv:record:manage",
            "inv:material:manage", "inv:stock:in", "inv:stock:out", "inv:stock:return", "inv:stock:check", "inv:stock:damage",
            "ctr:contract:manage", "ctr:plan:manage", "aft:review:create", "aft:complaint:manage", "aft:followup:create",
            "knw:article:manage", "knw:ai:use", "ntf:message:manage");

    // ------------------------- 租户管理 -------------------------

    @Override
    public PageResult<Map<String, Object>> tenants(long current, long size, String keyword, String status) {
        LambdaQueryWrapper<TntTenant> wrapper = new LambdaQueryWrapper<TntTenant>().orderByDesc(TntTenant::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(TntTenant::getName, keyword).or().like(TntTenant::getCode, keyword)
                    .or().like(TntTenant::getContactName, keyword));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(TntTenant::getStatus, status);
        }
        Page<TntTenant> page = tenantMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        Map<Long, TntPlan> plans = new HashMap<>();
        for (TntPlan p : planMapper.selectList(null)) {
            plans.put(p.getId(), p);
        }
        for (TntTenant t : page.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getName());
            m.put("code", t.getCode());
            m.put("logo", t.getLogo());
            m.put("contactName", t.getContactName());
            m.put("contactPhone", t.getContactPhone());
            m.put("address", t.getAddress());
            m.put("status", t.getStatus());
            m.put("planId", t.getPlanId());
            TntPlan plan = t.getPlanId() == null ? null : plans.get(t.getPlanId());
            m.put("planName", plan == null ? null : plan.getName());
            m.put("planExpiresAt", t.getPlanExpiresAt());
            m.put("trialEndsAt", t.getTrialEndsAt());
            m.put("userLimit", t.getUserLimit());
            m.put("storageLimitMb", t.getStorageLimitMb());
            m.put("userCount", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getTenantId, t.getId())));
            m.put("createdAt", t.getCreatedAt());
            m.put("remark", t.getRemark());
            records.add(m);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Map<String, Object> tenantDetail(Long id) {
        TntTenant tenant = requireTenant(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", tenant);
        result.put("plan", tenant.getPlanId() == null ? null : planMapper.selectById(tenant.getPlanId()));
        result.put("subscriptions", subscriptionMapper.selectList(new LambdaQueryWrapper<TntSubscription>()
                .eq(TntSubscription::getTenantId, id).orderByDesc(TntSubscription::getCreatedAt)));
        result.put("orders", orderMapper.selectList(new LambdaQueryWrapper<TntOrder>()
                .eq(TntOrder::getTenantId, id).orderByDesc(TntOrder::getCreatedAt)));
        result.put("userCount", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getTenantId, id)));
        return result;
    }

    private TntTenant requireTenant(Long id) {
        TntTenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw BizException.notFound("租户不存在");
        }
        return tenant;
    }

    private TntPlan requirePlan(Long planId) {
        TntPlan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new BizException(400, "套餐不存在");
        }
        return plan;
    }

    private TntPlan defaultPlan() {
        TntPlan plan = planMapper.selectOne(new LambdaQueryWrapper<TntPlan>().eq(TntPlan::getCode, "BASIC").last("limit 1"));
        if (plan == null) {
            throw new BizException(500, "系统未初始化基础套餐");
        }
        return plan;
    }

    @Override
    @Transactional
    public Long createTenant(TenantCreateDTO dto) {
        validateTenantCreate(dto);
        TntPlan plan = dto.planId() == null ? defaultPlan() : requirePlan(dto.planId());
        OffsetDateTime now = OffsetDateTime.now();
        TntTenant tenant = new TntTenant();
        tenant.setName(dto.name().trim());
        tenant.setCode(dto.code().trim().toLowerCase());
        tenant.setContactName(dto.contactName());
        tenant.setContactPhone(dto.contactPhone());
        tenant.setAddress(dto.address());
        tenant.setStatus("PENDING");
        tenant.setPlanId(plan.getId());
        tenant.setUserLimit(plan.getUserLimit());
        tenant.setStorageLimitMb(plan.getStorageLimitMb());
        if (dto.trialDays() != null && dto.trialDays() > 0) {
            tenant.setTrialEndsAt(now.plusDays(dto.trialDays()));
        }
        tenant.setRemark(dto.remark());
        tenantMapper.insert(tenant);
        initTenantDefaults(tenant.getId(), dto.adminUsername().trim(), dto.adminPassword());
        return tenant.getId();
    }

    private void validateTenantCreate(TenantCreateDTO dto) {
        if (dto.adminPassword() == null || dto.adminPassword().length() < 6) {
            throw new BizException(400, "管理员初始密码长度不能少于 6 位");
        }
        Long exists = tenantMapper.selectCount(new LambdaQueryWrapper<TntTenant>().eq(TntTenant::getCode, dto.code().trim().toLowerCase()));
        if (exists != null && exists > 0) {
            throw BizException.conflict("企业编码已存在");
        }
    }

    @Override
    @Transactional
    public Map<String, Object> registerTenant(TenantCreateDTO dto, String ip) {
        Long count = redisTemplate.opsForValue().increment("public:register:" + ip);
        if (count != null && count == 1L) {
            redisTemplate.expire("public:register:" + ip, Duration.ofHours(1));
        }
        if (count != null && count > 5) {
            throw new BizException(429, "注册提交过于频繁，请稍后再试");
        }
        TenantCreateDTO normalized = new TenantCreateDTO(dto.name(), dto.code(), dto.contactName(), dto.contactPhone(),
                dto.address(), dto.planId() == null ? defaultPlan().getId() : dto.planId(),
                dto.trialDays() == null ? 14 : dto.trialDays(), dto.adminUsername(), dto.adminPassword(),
                dto.remark() == null ? "自主注册" : dto.remark());
        Long id = createTenant(normalized);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantId", id);
        result.put("code", dto.code().trim().toLowerCase());
        result.put("status", "PENDING");
        result.put("message", "入驻申请已提交，平台审核通过后即可登录使用");
        return result;
    }

    private void initTenantDefaults(Long tenantId, String adminUsername, String adminPassword) {
        SysDept dept = new SysDept();
        dept.setTenantId(tenantId);
        dept.setParentId(0L);
        dept.setName("总部");
        dept.setSort(1);
        dept.setStatus(1);
        deptMapper.insert(dept);

        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getStatus, 1));

        Map<String, Long> roleIds = new LinkedHashMap<>();
        roleIds.put("BOSS", createRole(tenantId, "BOSS", "企业负责人", "ALL", "查看全部业务数据与经营分析"));
        roleIds.put("ADMIN", createRole(tenantId, "ADMIN", "企业管理员", "ALL", "管理本企业全部数据与系统配置"));
        roleIds.put("SUPERVISOR", createRole(tenantId, "SUPERVISOR", "维修主管", "DEPT_AND_CHILD", "管理工单、派单、技师与服务质量"));
        roleIds.put("DISPATCHER", createRole(tenantId, "DISPATCHER", "调度员", "ALL", "负责工单派单与人员排班"));
        roleIds.put("TECHNICIAN", createRole(tenantId, "TECHNICIAN", "维修技术人员", "SELF", "仅查看并处理分配给自己的工单"));
        roleIds.put("WAREHOUSE", createRole(tenantId, "WAREHOUSE", "仓库管理员", "ALL", "负责配件库存管理"));
        roleIds.put("FINANCE", createRole(tenantId, "FINANCE", "财务人员", "ALL", "负责报价审核、收款与退款"));
        roleIds.put("CUSTOMER_SERVICE", createRole(tenantId, "CUSTOMER_SERVICE", "客服人员", "ALL", "负责客户受理、报修与售后回访"));
        roleIds.put("CUSTOMER", createRole(tenantId, "CUSTOMER", "普通客户", "SELF", "仅查看自己的报修与服务记录"));

        for (Map.Entry<String, Long> entry : roleIds.entrySet()) {
            String roleKey = entry.getKey();
            Long roleId = entry.getValue();
            for (SysMenu m : menus) {
                if (menuAllowedForRole(roleKey, m)) {
                    SysRoleMenu rm = new SysRoleMenu();
                    rm.setTenantId(tenantId);
                    rm.setRoleId(roleId);
                    rm.setMenuId(m.getId());
                    roleMenuMapper.insert(rm);
                }
            }
        }

        SysUser admin = new SysUser();
        admin.setTenantId(tenantId);
        admin.setUsername(adminUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setNickname("企业管理员");
        admin.setDeptId(dept.getId());
        admin.setStatus(1);
        userMapper.insert(admin);

        SysUserRole userRole = new SysUserRole();
        userRole.setTenantId(tenantId);
        userRole.setUserId(admin.getId());
        userRole.setRoleId(roleIds.get("ADMIN"));
        userRoleMapper.insert(userRole);
    }

    private Long createRole(Long tenantId, String roleKey, String roleName, String scope, String remark) {
        SysRole role = new SysRole();
        role.setTenantId(tenantId);
        role.setRoleKey(roleKey);
        role.setRoleName(roleName);
        role.setDataScope(scope);
        role.setStatus(1);
        role.setBuiltIn(1);
        role.setRemark(remark);
        roleMapper.insert(role);
        return role.getId();
    }

    private boolean isPlatformMenu(SysMenu m) {
        return (m.getPerms() != null && m.getPerms().startsWith("platform:"))
                || (m.getPath() != null && m.getPath().startsWith("/platform"));
    }

    private boolean menuAllowedForRole(String roleKey, SysMenu m) {
        if (isPlatformMenu(m)) {
            return false;
        }
        String path = m.getPath() == null ? "" : m.getPath();
        String perms = m.getPerms() == null ? "" : m.getPerms();
        if ("BOSS".equals(roleKey) || "ADMIN".equals(roleKey)) {
            return true;
        }
        return switch (roleKey) {
            case "SUPERVISOR" -> SKILL_PATH_SUPERVISOR.contains(path) || SKILL_PERM_SUPERVISOR.contains(perms);
            case "DISPATCHER" -> Set.of("/dashboard", "/customer", "/work-order", "/dispatch", "/service", "/notification").contains(path)
                    || Set.of("wko:order:create", "wko:order:edit", "wko:order:assign", "wko:order:reassign", "wko:order:cancel",
                    "dsp:dispatch:manual", "dsp:schedule:manage", "dsp:profile:manage", "cus:customer:list", "srv:record:list").contains(perms);
            case "TECHNICIAN" -> Set.of("/dashboard", "/work-order", "/service", "/ai", "/notification").contains(path)
                    || Set.of("wko:order:accept", "wko:order:reject", "srv:record:manage", "knw:ai:use", "aft:review:list").contains(perms);
            case "WAREHOUSE" -> Set.of("/dashboard", "/inventory", "/notification").contains(path) || perms.startsWith("inv:");
            case "FINANCE" -> Set.of("/dashboard", "/finance", "/work-order", "/customer", "/analysis", "/notification").contains(path)
                    || perms.startsWith("fin:") || Set.of("wko:order:list", "cus:customer:list", "rpt:analysis:view", "ntf:message:list").contains(perms);
            case "CUSTOMER_SERVICE" -> Set.of("/dashboard", "/customer", "/device", "/work-order", "/aftersale", "/notification").contains(path)
                    || Set.of("cus:customer:create", "cus:customer:edit", "cus:customer:import", "cus:customer:export",
                    "ast:device:create", "ast:device:edit", "wko:order:create", "wko:order:edit", "wko:order:cancel",
                    "aft:review:create", "aft:complaint:manage", "aft:followup:create", "ntf:message:list").contains(perms);
            case "CUSTOMER" -> Set.of("/work-order", "/aftersale", "/notification").contains(path) || "aft:review:create".equals(perms);
            default -> false;
        };
    }

    @Override
    public void approveTenant(Long id) {
        TntTenant tenant = requireTenant(id);
        if (!List.of("PENDING", "REJECTED").contains(tenant.getStatus())) {
            throw new BizException(400, "仅待审核或已驳回的租户可以审核通过");
        }
        OffsetDateTime now = OffsetDateTime.now();
        TntPlan plan = tenant.getPlanId() == null ? defaultPlan() : requirePlan(tenant.getPlanId());
        tenant.setStatus("ACTIVE");
        tenant.setPlanId(plan.getId());
        tenant.setUserLimit(plan.getUserLimit());
        tenant.setStorageLimitMb(plan.getStorageLimitMb());
        if (tenant.getPlanExpiresAt() == null || tenant.getPlanExpiresAt().isBefore(now)) {
            if (tenant.getTrialEndsAt() != null && tenant.getTrialEndsAt().isAfter(now)) {
                tenant.setPlanExpiresAt(tenant.getTrialEndsAt());
            } else {
                tenant.setPlanExpiresAt(now.plusDays(30));
            }
        }
        tenantMapper.updateById(tenant);
    }

    @Override
    public void rejectTenant(Long id) {
        TntTenant tenant = requireTenant(id);
        if (!"PENDING".equals(tenant.getStatus())) {
            throw new BizException(400, "仅待审核的租户可以驳回");
        }
        tenant.setStatus("REJECTED");
        tenantMapper.updateById(tenant);
    }

    @Override
    public void updateTenantStatus(Long id, String status) {
        TntTenant tenant = requireTenant(id);
        if (!List.of("ACTIVE", "DISABLED").contains(status)) {
            throw new BizException(400, "状态只能是 ACTIVE 或 DISABLED");
        }
        if ("CANCELLED".equals(tenant.getStatus())) {
            throw new BizException(400, "已注销的租户不允许修改状态");
        }
        if ("ACTIVE".equals(status) && "PENDING".equals(tenant.getStatus())) {
            throw new BizException(400, "待审核租户请先执行审核通过");
        }
        tenant.setStatus(status);
        tenantMapper.updateById(tenant);
    }

    @Override
    @Transactional
    public void cancelTenant(Long id, String reason) {
        TntTenant tenant = requireTenant(id);
        if ("CANCELLED".equals(tenant.getStatus())) {
            throw new BizException(400, "该租户已注销");
        }
        tenant.setStatus("CANCELLED");
        tenant.setRemark((tenant.getRemark() == null ? "" : tenant.getRemark()) + "（注销原因：" + (reason == null ? "未说明" : reason) + "）");
        tenantMapper.updateById(tenant);
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getTenantId, id).set(SysUser::getStatus, 0));
    }

    // ------------------------- 订阅与订单 -------------------------

    @Override
    @Transactional
    public Long createRenewOrder(Long tenantId, RenewDTO dto) {
        requireTenant(tenantId);
        TntPlan plan = requirePlan(dto.planId());
        if (dto.idempotencyKey() != null && !dto.idempotencyKey().isBlank()) {
            TntOrder existing = orderMapper.selectOne(new LambdaQueryWrapper<TntOrder>()
                    .eq(TntOrder::getTenantId, tenantId).eq(TntOrder::getIdempotencyKey, dto.idempotencyKey()).last("limit 1"));
            if (existing != null) {
                return existing.getId();
            }
        }
        TntOrder order = new TntOrder();
        order.setTenantId(tenantId);
        order.setOrderNo(bizNoService.next("SUB", 4));
        order.setPlanId(plan.getId());
        order.setPeriodMonths(dto.periodMonths());
        order.setAmount(plan.getPrice().multiply(BigDecimal.valueOf(dto.periodMonths())));
        order.setStatus("PENDING");
        order.setRemark(dto.remark());
        order.setIdempotencyKey(dto.idempotencyKey() == null || dto.idempotencyKey().isBlank() ? null : dto.idempotencyKey());
        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException e) {
            TntOrder existing = orderMapper.selectOne(new LambdaQueryWrapper<TntOrder>()
                    .eq(TntOrder::getTenantId, tenantId).eq(TntOrder::getIdempotencyKey, dto.idempotencyKey()).last("limit 1"));
            if (existing != null) {
                return existing.getId();
            }
            throw e;
        }
        return order.getId();
    }

    @Override
    @Transactional
    public TntOrder payOrder(Long orderId, String channel) {
        TntOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("订单不存在");
        }
        if ("PAID".equals(order.getStatus())) {
            return order;
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new BizException(400, "仅待支付订单可以确认收款");
        }
        if (channel != null && List.of("WECHAT", "ALIPAY").contains(channel.toUpperCase())) {
            throw new BizException(400, "在线支付网关尚未配置/接入，无法自动完成支付；请使用对公转账后由平台人工确认（OFFLINE）");
        }
        TntTenant tenant = requireTenant(order.getTenantId());
        TntPlan plan = requirePlan(order.getPlanId());
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime start = tenant.getPlanExpiresAt() != null && tenant.getPlanExpiresAt().isAfter(now)
                ? tenant.getPlanExpiresAt() : now;
        OffsetDateTime end = start.plusMonths(order.getPeriodMonths());

        order.setStatus("PAID");
        order.setPaymentChannel(channel == null || channel.isBlank() ? "OFFLINE" : channel.toUpperCase());
        order.setPaidAt(now);
        orderMapper.updateById(order);

        TntSubscription subscription = new TntSubscription();
        subscription.setTenantId(tenant.getId());
        subscription.setPlanId(plan.getId());
        subscription.setOrderNo(order.getOrderNo());
        subscription.setPeriodMonths(order.getPeriodMonths());
        subscription.setAmount(order.getAmount());
        subscription.setStartAt(start);
        subscription.setEndAt(end);
        subscription.setStatus("ACTIVE");
        subscription.setRemark("平台确认线下收款后开通/续费");
        subscriptionMapper.insert(subscription);

        tenant.setPlanId(plan.getId());
        tenant.setPlanExpiresAt(end);
        tenant.setUserLimit(plan.getUserLimit());
        tenant.setStorageLimitMb(plan.getStorageLimitMb());
        if ("EXPIRED".equals(tenant.getStatus())) {
            tenant.setStatus("ACTIVE");
        }
        tenantMapper.updateById(tenant);
        return order;
    }

    @Override
    public PageResult<Map<String, Object>> orders(long current, long size, String status, Long tenantId, String keyword) {
        LambdaQueryWrapper<TntOrder> wrapper = new LambdaQueryWrapper<TntOrder>().orderByDesc(TntOrder::getCreatedAt);
        if (status != null && !status.isBlank()) {
            wrapper.eq(TntOrder::getStatus, status);
        }
        if (tenantId != null) {
            wrapper.eq(TntOrder::getTenantId, tenantId);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(TntOrder::getOrderNo, keyword);
        }
        Page<TntOrder> page = orderMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        Map<Long, TntTenant> tenants = new HashMap<>();
        for (TntTenant t : tenantMapper.selectList(null)) {
            tenants.put(t.getId(), t);
        }
        Map<Long, TntPlan> plans = new HashMap<>();
        for (TntPlan p : planMapper.selectList(null)) {
            plans.put(p.getId(), p);
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (TntOrder o : page.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("tenantId", o.getTenantId());
            TntTenant t = tenants.get(o.getTenantId());
            m.put("tenantName", t == null ? null : t.getName());
            m.put("planId", o.getPlanId());
            TntPlan p = plans.get(o.getPlanId());
            m.put("planName", p == null ? null : p.getName());
            m.put("periodMonths", o.getPeriodMonths());
            m.put("amount", o.getAmount());
            m.put("status", o.getStatus());
            m.put("paymentChannel", o.getPaymentChannel());
            m.put("paidAt", o.getPaidAt());
            m.put("remark", o.getRemark());
            m.put("createdAt", o.getCreatedAt());
            records.add(m);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    // ------------------------- 套餐 -------------------------

    @Override
    public List<TntPlan> plans() {
        return planMapper.selectList(new LambdaQueryWrapper<TntPlan>().orderByAsc(TntPlan::getSort, TntPlan::getId));
    }

    @Override
    public Long savePlan(Long id, PlanDTO dto) {
        String code = dto.code().trim().toUpperCase();
        if (dto.price().signum() < 0) {
            throw new BizException(400, "套餐价格不能为负数");
        }
        if (dto.userLimit() != null && dto.userLimit() < 1) {
            throw new BizException(400, "用户数量上限必须大于 0");
        }
        if (id == null) {
            Long exists = planMapper.selectCount(new LambdaQueryWrapper<TntPlan>().eq(TntPlan::getCode, code));
            if (exists != null && exists > 0) {
                throw BizException.conflict("套餐编码已存在");
            }
            TntPlan plan = new TntPlan();
            applyPlan(plan, dto, code);
            planMapper.insert(plan);
            return plan.getId();
        }
        TntPlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw BizException.notFound("套餐不存在");
        }
        Long exists = planMapper.selectCount(new LambdaQueryWrapper<TntPlan>().eq(TntPlan::getCode, code).ne(TntPlan::getId, id));
        if (exists != null && exists > 0) {
            throw BizException.conflict("套餐编码已存在");
        }
        applyPlan(plan, dto, code);
        planMapper.updateById(plan);
        return id;
    }

    private void applyPlan(TntPlan plan, PlanDTO dto, String code) {
        plan.setCode(code);
        plan.setName(dto.name().trim());
        plan.setPrice(dto.price());
        plan.setPeriodUnit(dto.periodUnit() == null || dto.periodUnit().isBlank() ? "MONTH" : dto.periodUnit());
        plan.setUserLimit(dto.userLimit() == null ? 3 : dto.userLimit());
        plan.setStorageLimitMb(dto.storageLimitMb() == null ? 1024 : dto.storageLimitMb());
        plan.setFeatures(dto.features() == null ? "" : dto.features());
        plan.setDescription(dto.description());
        plan.setStatus(dto.status() == null ? 1 : dto.status());
        plan.setSort(dto.sort() == null ? 0 : dto.sort());
    }

    // ------------------------- 平台经营统计 -------------------------

    @Override
    public Map<String, Object> stats() {
        List<TntTenant> tenants = tenantMapper.selectList(null);
        int active = 0;
        int pending = 0;
        int disabled = 0;
        int expired = 0;
        int cancelled = 0;
        Map<String, Integer> planDist = new LinkedHashMap<>();
        Map<Long, String> planNames = new HashMap<>();
        for (TntPlan p : planMapper.selectList(null)) {
            planNames.put(p.getId(), p.getName());
        }
        for (TntTenant t : tenants) {
            switch (t.getStatus() == null ? "" : t.getStatus()) {
                case "ACTIVE" -> active++;
                case "PENDING" -> pending++;
                case "DISABLED" -> disabled++;
                case "EXPIRED" -> expired++;
                case "CANCELLED" -> cancelled++;
                default -> {
                }
            }
            String planName = t.getPlanId() == null ? "未分配" : planNames.getOrDefault(t.getPlanId(), "未知");
            planDist.merge(planName, 1, Integer::sum);
        }
        List<TntOrder> orders = orderMapper.selectList(null);
        BigDecimal paidAmount = BigDecimal.ZERO;
        int paidOrders = 0;
        for (TntOrder o : orders) {
            if ("PAID".equals(o.getStatus())) {
                paidAmount = paidAmount.add(o.getAmount());
                paidOrders++;
            }
        }
        OffsetDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toOffsetDateTime();
        long newTenantsThisMonth = tenants.stream().filter(t -> t.getCreatedAt() != null && !t.getCreatedAt().isBefore(monthStart)).count();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantTotal", tenants.size());
        result.put("activeTenants", active);
        result.put("pendingTenants", pending);
        result.put("disabledTenants", disabled);
        result.put("expiredTenants", expired);
        result.put("cancelledTenants", cancelled);
        result.put("newTenantsThisMonth", newTenantsThisMonth);
        result.put("planCount", planNames.size());
        result.put("orderTotal", orders.size());
        result.put("paidOrderCount", paidOrders);
        result.put("paidAmount", paidAmount);
        List<Map<String, Object>> planDistribution = new ArrayList<>();
        for (Map.Entry<String, Integer> e : planDist.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("planName", e.getKey());
            m.put("count", e.getValue());
            planDistribution.add(m);
        }
        result.put("planDistribution", planDistribution);
        return result;
    }
}
