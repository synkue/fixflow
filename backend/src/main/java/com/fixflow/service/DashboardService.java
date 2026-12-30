package com.fixflow.service;

import java.time.LocalDate;
import java.util.Map;

public interface DashboardService {
    Map<String, Object> all(LocalDate start, LocalDate end);

    Map<String, Object> overview(LocalDate start, LocalDate end);

    /** 采集当日经营数据快照写入 rpt_daily_statistics（幂等更新）。 */
    void snapshotToday();
}
