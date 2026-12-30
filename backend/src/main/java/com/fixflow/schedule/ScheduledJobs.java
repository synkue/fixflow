package com.fixflow.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.OrderStatus;
import com.fixflow.entity.CtrContract;
import com.fixflow.entity.TntTenant;
import com.fixflow.entity.WkoOrder;
import com.fixflow.mapper.TntTenantMapper;
import com.fixflow.mapper.WkoOrderMapper;
import com.fixflow.service.ContractService;
import com.fixflow.service.DashboardService;
import com.fixflow.service.NotificationService;
import com.fixflow.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 定时任务：工单超时提醒、合同到期提醒与状态更新、保养计划自动生成工单、每日经营快照。
 * 每个任务按租户逐一设置租户上下文，保证跨租户任务的数据隔离。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledJobs {
    private final TntTenantMapper tenantMapper;
    private final WkoOrderMapper orderMapper;
    private final ContractService contractService;
    private final DashboardService dashboardService;
    private final NotificationService notificationService;
    private final StringRedisTemplate redisTemplate;

    private List<TntTenant> activeTenants() {
        return tenantMapper.selectList(new LambdaQueryWrapper<TntTenant>().eq(TntTenant::getStatus, "ACTIVE"));
    }

    @Scheduled(cron = "0 */10 * * * *")
    public void overdueReminders() {
        for (TntTenant tenant : activeTenants()) {
            try {
                TenantContext.runWith(tenant.getId(), () -> {
                    List<WkoOrder> overdue = orderMapper.selectList(new LambdaQueryWrapper<WkoOrder>()
                            .notIn(WkoOrder::getStatus, List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED, OrderStatus.CLOSED))
                            .isNotNull(WkoOrder::getSlaDeadline)
                            .lt(WkoOrder::getSlaDeadline, OffsetDateTime.now()));
                    for (WkoOrder order : overdue) {
                        String key = "notify:overdue:" + tenant.getId() + ":" + order.getId();
                        Boolean first = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(12));
                        if (Boolean.TRUE.equals(first)) {
                            notificationService.sendToRoles(List.of("ADMIN", "BOSS", "SUPERVISOR", "DISPATCHER"),
                                    "工单超时提醒 " + order.getOrderNo(),
                                    "工单 " + order.getOrderNo() + " 已超过服务时限（" + OrderStatus.label(order.getStatus()) + "），请尽快处理。",
                                    "ORDER", "ORDER", order.getId());
                        }
                    }
                });
            } catch (Exception e) {
                log.warn("租户 {} 工单超时提醒任务失败: {}", tenant.getId(), e.getMessage());
            }
        }
    }

    @Scheduled(cron = "0 5 0 * * *")
    public void dailyMaintenance() {
        for (TntTenant tenant : activeTenants()) {
            try {
                TenantContext.runWith(tenant.getId(), () -> {
                    int expired = contractService.expireContracts();
                    int generated = contractService.generateDuePlanOrders();
                    for (CtrContract contract : contractService.expiringContracts(30)) {
                        String key = "notify:contract:" + tenant.getId() + ":" + contract.getId() + ":" + contract.getEndDate();
                        Boolean first = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofDays(7));
                        if (Boolean.TRUE.equals(first)) {
                            notificationService.sendToAdmins("合同到期提醒 " + contract.getContractNo(),
                                    "合同【" + contract.getName() + "】将于 " + contract.getEndDate() + " 到期，请及时联系客户续签。",
                                    "CONTRACT", "CONTRACT", contract.getId());
                        }
                    }
                    dashboardService.snapshotToday();
                    log.info("租户 {} 每日任务完成：过期合同 {} 个，自动生成保养工单 {} 个", tenant.getId(), expired, generated);
                });
            } catch (Exception e) {
                log.warn("租户 {} 每日任务失败: {}", tenant.getId(), e.getMessage());
            }
        }
    }
}
