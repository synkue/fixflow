package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.entity.RptDailyStatistics;
import com.fixflow.mapper.DashboardMapper;
import com.fixflow.mapper.RptDailyStatisticsMapper;
import com.fixflow.service.DashboardService;
import com.fixflow.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {
    private final DashboardMapper dashboardMapper;
    private final RptDailyStatisticsMapper dailyStatisticsMapper;

    private LocalDate defaultStart(LocalDate start) {
        return start == null ? LocalDate.now().minusDays(29) : start;
    }

    private LocalDate defaultEnd(LocalDate end) {
        return end == null ? LocalDate.now() : end;
    }

    private OffsetDateTime toTs(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private record DateRange(OffsetDateTime startTs, OffsetDateTime endTs, LocalDate start, LocalDate end) {}

    private DateRange range(LocalDate start, LocalDate end) {
        LocalDate s = defaultStart(start);
        LocalDate e = defaultEnd(end);
        if (e.isBefore(s)) {
            throw new BizException(400, "结束日期不能早于开始日期");
        }
        if (s.plusDays(366).isBefore(e)) {
            throw new BizException(400, "查询时间范围不能超过一年");
        }
        return new DateRange(toTs(s), toTs(e.plusDays(1)), s, e);
    }

    private Map<String, Object> overviewInternal(LocalDate start, LocalDate end) {
        DateRange r = range(start, end);
        LocalDate today = LocalDate.now();
        OffsetDateTime todayStart = toTs(today);
        OffsetDateTime tomorrowStart = toTs(today.plusDays(1));
        OffsetDateTime monthStart = toTs(today.withDayOfMonth(1));
        Map<String, Object> overview = dashboardMapper.selectOverview(r.startTs(), r.endTs(), todayStart, tomorrowStart, monthStart, OffsetDateTime.now());
        if (overview == null) {
            overview = new LinkedHashMap<>();
        }
        long total = toLong(overview.get("totalOrders"));
        long completed = toLong(overview.get("completedCount"));
        overview.put("completionRate", total == 0 ? BigDecimal.ZERO :
                BigDecimal.valueOf(completed * 100.0 / total).setScale(1, RoundingMode.HALF_UP));
        overview.put("rangeStart", r.start().toString());
        overview.put("rangeEnd", r.end().toString());
        return overview;
    }

    private long toLong(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        return 0L;
    }

    @Override
    public Map<String, Object> overview(LocalDate start, LocalDate end) {
        return overviewInternal(start, end);
    }

    @Override
    public Map<String, Object> all(LocalDate start, LocalDate end) {
        DateRange r = range(start, end);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overview", overviewInternal(start, end));

        // 填充缺失日期
        List<String> dates = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (LocalDate d = r.start(); !d.isAfter(r.end()); d = d.plusDays(1)) {
            dates.add(fmt.format(d));
        }

        // 工单趋势
        Map<String, Map<String, Object>> orderMap = new LinkedHashMap<>();
        for (Map<String, Object> m : dashboardMapper.selectOrderTrend(r.startTs(), r.endTs())) {
            orderMap.put(String.valueOf(m.get("date")), m);
        }
        List<Map<String, Object>> orderTrend = new ArrayList<>();
        for (String date : dates) {
            Map<String, Object> m = orderMap.get(date);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date);
            item.put("created", m == null ? 0 : m.get("created"));
            item.put("completed", m == null ? 0 : m.get("completed"));
            orderTrend.add(item);
        }
        result.put("orderTrend", orderTrend);

        // 收入趋势
        Map<String, Map<String, Object>> revenueMap = new LinkedHashMap<>();
        for (Map<String, Object> m : dashboardMapper.selectRevenueTrend(r.startTs(), r.endTs())) {
            revenueMap.put(String.valueOf(m.get("date")), m);
        }
        List<Map<String, Object>> revenueTrend = new ArrayList<>();
        for (String date : dates) {
            Map<String, Object> m = revenueMap.get(date);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date);
            item.put("revenue", m == null ? BigDecimal.ZERO : m.get("revenue"));
            revenueTrend.add(item);
        }
        result.put("revenueTrend", revenueTrend);

        // 工单状态分布
        List<Map<String, Object>> statusDistribution = new ArrayList<>();
        for (Map<String, Object> m : dashboardMapper.selectStatusDistribution(r.startTs(), r.endTs())) {
            Map<String, Object> item = new LinkedHashMap<>(m);
            item.put("statusLabel", OrderStatus.label(String.valueOf(m.get("status"))));
            statusDistribution.add(item);
        }
        result.put("statusDistribution", statusDistribution);

        result.put("faultDistribution", dashboardMapper.selectFaultDistribution(r.startTs(), r.endTs()));
        result.put("technicianWorkload", dashboardMapper.selectTechnicianWorkload(r.startTs(), r.endTs()));

        // 满意度趋势
        Map<String, Map<String, Object>> satMap = new LinkedHashMap<>();
        for (Map<String, Object> m : dashboardMapper.selectSatisfactionTrend(r.startTs(), r.endTs())) {
            satMap.put(String.valueOf(m.get("date")), m);
        }
        List<Map<String, Object>> satisfactionTrend = new ArrayList<>();
        for (String date : dates) {
            Map<String, Object> m = satMap.get(date);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date);
            item.put("rating", m == null ? null : m.get("rating"));
            item.put("count", m == null ? 0 : m.get("count"));
            satisfactionTrend.add(item);
        }
        result.put("satisfactionTrend", satisfactionTrend);
        result.put("materialConsumption", dashboardMapper.selectMaterialConsumption(r.startTs(), r.endTs()));
        return result;
    }

    @Override
    public void snapshotToday() {
        Long tenantId = TenantContext.get();
        if (tenantId == null || tenantId <= 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        Map<String, Object> overview = overviewInternal(today, today);
        RptDailyStatistics existing = dailyStatisticsMapper.selectOne(new LambdaQueryWrapper<RptDailyStatistics>()
                .eq(RptDailyStatistics::getStatDate, today).last("limit 1"));
        RptDailyStatistics stat = existing == null ? new RptDailyStatistics() : existing;
        stat.setStatDate(today);
        stat.setNewOrders((int) toLong(overview.get("todayNewOrders")));
        stat.setCompletedOrders((int) toLong(overview.get("completedCount")));
        stat.setCancelledOrders((int) toLong(overview.get("cancelledCount")));
        stat.setRevenue(toDecimal(overview.get("todayRevenue")));
        stat.setUnpaidAmount(toDecimal(overview.get("unpaidAmount")));
        stat.setAvgSatisfaction(toDecimal(overview.get("avgSatisfaction")));
        stat.setRepairCost(toDecimal(overview.get("repairCost")));
        if (existing == null) {
            dailyStatisticsMapper.insert(stat);
        } else {
            dailyStatisticsMapper.updateById(stat);
        }
    }

    private BigDecimal toDecimal(Object v) {
        if (v instanceof BigDecimal b) {
            return b;
        }
        if (v instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        return BigDecimal.ZERO;
    }
}
