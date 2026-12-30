package com.fixflow.mapper;

import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public interface DashboardMapper {
    Map<String, Object> selectOverview(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end,
                                       @Param("todayStart") OffsetDateTime todayStart,
                                       @Param("tomorrowStart") OffsetDateTime tomorrowStart,
                                       @Param("monthStart") OffsetDateTime monthStart,
                                       @Param("now") OffsetDateTime now);

    List<Map<String, Object>> selectOrderTrend(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    List<Map<String, Object>> selectRevenueTrend(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    List<Map<String, Object>> selectStatusDistribution(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    List<Map<String, Object>> selectFaultDistribution(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    List<Map<String, Object>> selectTechnicianWorkload(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    List<Map<String, Object>> selectSatisfactionTrend(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);

    List<Map<String, Object>> selectMaterialConsumption(@Param("start") OffsetDateTime start, @Param("end") OffsetDateTime end);
}
