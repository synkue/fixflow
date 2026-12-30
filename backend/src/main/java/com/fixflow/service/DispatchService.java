package com.fixflow.service;

import com.fixflow.dto.ScheduleDTO;
import com.fixflow.dto.TechnicianProfileDTO;
import com.fixflow.vo.DispatchRecommendVO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DispatchService {
    List<Map<String, Object>> profiles();

    Long saveProfile(TechnicianProfileDTO dto);

    List<Map<String, Object>> schedules(LocalDate start, LocalDate end);

    Long saveSchedule(ScheduleDTO dto);

    void deleteSchedule(Long id);

    List<DispatchRecommendVO> recommend(Long orderId);
}
