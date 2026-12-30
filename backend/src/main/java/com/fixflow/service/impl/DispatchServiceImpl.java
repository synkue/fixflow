package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.ScheduleDTO;
import com.fixflow.dto.TechnicianProfileDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.service.DispatchService;
import com.fixflow.vo.DispatchRecommendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DispatchServiceImpl implements DispatchService {
    private static final List<String> ACTIVE_STATUSES = List.of("PENDING_ACCEPT", "ACCEPTED", "PENDING_VISIT",
            "IN_SERVICE", "PENDING_QUOTE", "PENDING_CONFIRM", "PENDING_PARTS", "PENDING_REVIEW");

    private final DspTechnicianProfileMapper profileMapper;
    private final DspScheduleMapper scheduleMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final WkoOrderMapper orderMapper;

    private List<SysUser> technicianUsers() {
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, "TECHNICIAN").last("limit 1"));
        if (role == null) {
            return List.of();
        }
        List<SysUserRole> urs = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, role.getId()));
        if (urs.isEmpty()) {
            return List.of();
        }
        List<Long> ids = urs.stream().map(SysUserRole::getUserId).toList();
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getId, ids).orderByAsc(SysUser::getId));
    }

    @Override
    public List<Map<String, Object>> profiles() {
        Map<Long, DspTechnicianProfile> profileMap = new HashMap<>();
        for (DspTechnicianProfile p : profileMapper.selectList(null)) {
            profileMap.put(p.getUserId(), p);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysUser u : technicianUsers()) {
            DspTechnicianProfile p = profileMap.get(u.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getId());
            m.put("nickname", u.getNickname());
            m.put("phone", u.getPhone());
            m.put("hasProfile", p != null);
            m.put("profileId", p == null ? null : p.getId());
            m.put("skills", p == null ? null : p.getSkills());
            m.put("skillLevel", p == null ? null : p.getSkillLevel());
            m.put("serviceAreas", p == null ? null : p.getServiceAreas());
            m.put("currentStatus", p == null ? "AVAILABLE" : p.getCurrentStatus());
            m.put("maxOrders", p == null ? 5 : p.getMaxOrders());
            m.put("rating", p == null ? new BigDecimal("5.00") : p.getRating());
            m.put("completedOrders", p == null ? 0 : p.getCompletedOrders());
            m.put("avgResponseMinutes", p == null ? 0 : p.getAvgResponseMinutes());
            m.put("lat", p == null ? null : p.getLat());
            m.put("lng", p == null ? null : p.getLng());
            result.add(m);
        }
        return result;
    }

    @Override
    public Long saveProfile(TechnicianProfileDTO dto) {
        SysUser user = userMapper.selectById(dto.userId());
        if (user == null) {
            throw new BizException(400, "用户不存在");
        }
        DspTechnicianProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<DspTechnicianProfile>()
                .eq(DspTechnicianProfile::getUserId, dto.userId()).last("limit 1"));
        boolean create = profile == null;
        if (create) {
            profile = new DspTechnicianProfile();
            profile.setUserId(dto.userId());
            profile.setCurrentStatus("AVAILABLE");
            profile.setMaxOrders(dto.maxOrders() == null || dto.maxOrders() < 1 ? 5 : dto.maxOrders());
            profile.setRating(new BigDecimal("5.00"));
            profile.setCompletedOrders(0);
            profile.setAvgResponseMinutes(0);
        }
        if (dto.skills() != null) {
            profile.setSkills(dto.skills().trim().toUpperCase());
        }
        if (dto.skillLevel() != null && !dto.skillLevel().isBlank()) {
            if (!List.of("JUNIOR", "INTERMEDIATE", "SENIOR", "EXPERT").contains(dto.skillLevel())) {
                throw new BizException(400, "无效的技能等级");
            }
            profile.setSkillLevel(dto.skillLevel());
        } else if (create) {
            profile.setSkillLevel("JUNIOR");
        }
        if (dto.serviceAreas() != null) {
            profile.setServiceAreas(dto.serviceAreas().trim());
        }
        if (dto.currentStatus() != null && !dto.currentStatus().isBlank()) {
            if (!List.of("AVAILABLE", "BUSY", "OFFLINE").contains(dto.currentStatus())) {
                throw new BizException(400, "无效的技师状态");
            }
            profile.setCurrentStatus(dto.currentStatus());
        }
        if (dto.maxOrders() != null) {
            if (dto.maxOrders() < 1 || dto.maxOrders() > 50) {
                throw new BizException(400, "最大接单数量须在 1-50 之间");
            }
            profile.setMaxOrders(dto.maxOrders());
        }
        profile.setLat(dto.lat());
        profile.setLng(dto.lng());
        if (create) {
            profileMapper.insert(profile);
        } else {
            profileMapper.updateById(profile);
        }
        return profile.getId();
    }

    @Override
    public List<Map<String, Object>> schedules(LocalDate start, LocalDate end) {
        LambdaQueryWrapper<DspSchedule> wrapper = new LambdaQueryWrapper<DspSchedule>()
                .orderByAsc(DspSchedule::getWorkDate, DspSchedule::getTechnicianId);
        if (start != null) {
            wrapper.ge(DspSchedule::getWorkDate, start);
        }
        if (end != null) {
            wrapper.le(DspSchedule::getWorkDate, end);
        }
        Map<Long, SysUser> users = new HashMap<>();
        for (SysUser u : userMapper.selectList(null)) {
            users.put(u.getId(), u);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (DspSchedule s : scheduleMapper.selectList(wrapper)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("technicianId", s.getTechnicianId());
            SysUser u = users.get(s.getTechnicianId());
            m.put("technicianName", u == null ? null : u.getNickname());
            m.put("workDate", s.getWorkDate());
            m.put("shift", s.getShift());
            m.put("area", s.getArea());
            m.put("remark", s.getRemark());
            result.add(m);
        }
        return result;
    }

    @Override
    public Long saveSchedule(ScheduleDTO dto) {
        if (userMapper.selectById(dto.technicianId()) == null) {
            throw new BizException(400, "技术人员不存在");
        }
        if (!List.of("FULL", "MORNING", "AFTERNOON", "OFF", "LEAVE").contains(dto.shift())) {
            throw new BizException(400, "无效的班次");
        }
        DspSchedule schedule = scheduleMapper.selectOne(new LambdaQueryWrapper<DspSchedule>()
                .eq(DspSchedule::getTechnicianId, dto.technicianId())
                .eq(DspSchedule::getWorkDate, dto.workDate()).last("limit 1"));
        if (schedule == null) {
            schedule = new DspSchedule();
            schedule.setTechnicianId(dto.technicianId());
            schedule.setWorkDate(dto.workDate());
            schedule.setShift(dto.shift());
            schedule.setArea(dto.area());
            schedule.setRemark(dto.remark());
            scheduleMapper.insert(schedule);
        } else {
            schedule.setShift(dto.shift());
            schedule.setArea(dto.area());
            schedule.setRemark(dto.remark());
            scheduleMapper.updateById(schedule);
        }
        return schedule.getId();
    }

    @Override
    public void deleteSchedule(Long id) {
        if (scheduleMapper.deleteById(id) == 0) {
            throw BizException.notFound("排班记录不存在");
        }
    }

    @Override
    public List<DispatchRecommendVO> recommend(Long orderId) {
        WkoOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        LocalDate today = LocalDate.now();
        Map<Long, DspTechnicianProfile> profileMap = new HashMap<>();
        for (DspTechnicianProfile p : profileMapper.selectList(null)) {
            profileMap.put(p.getUserId(), p);
        }
        List<DispatchRecommendVO> result = new ArrayList<>();
        for (SysUser u : technicianUsers()) {
            DspTechnicianProfile p = profileMap.get(u.getId());
            String skills = p == null || p.getSkills() == null ? "" : p.getSkills();
            String areas = p == null || p.getServiceAreas() == null ? "" : p.getServiceAreas();
            String status = p == null ? "AVAILABLE" : p.getCurrentStatus();
            int maxOrders = p == null || p.getMaxOrders() == null ? 5 : p.getMaxOrders();
            BigDecimal rating = p == null || p.getRating() == null ? new BigDecimal("5.00") : p.getRating();

            long active = orderMapper.selectCount(new LambdaQueryWrapper<WkoOrder>()
                    .eq(WkoOrder::getTechnicianId, u.getId()).in(WkoOrder::getStatus, ACTIVE_STATUSES));
            int activeInt = (int) active;

            DspSchedule schedule = scheduleMapper.selectOne(new LambdaQueryWrapper<DspSchedule>()
                    .eq(DspSchedule::getTechnicianId, u.getId()).eq(DspSchedule::getWorkDate, today).last("limit 1"));
            String shift = schedule == null ? null : schedule.getShift();
            boolean unavailable = "OFFLINE".equals(status) || "LEAVE".equals(shift) || "OFF".equals(shift);

            List<String> breakdown = new ArrayList<>();
            BigDecimal score = BigDecimal.ZERO;

            BigDecimal skillScore;
            String category = order.getFaultCategory() == null ? "" : order.getFaultCategory();
            if (category.isBlank() || "MAINTENANCE".equals(category)) {
                skillScore = new BigDecimal("20");
                breakdown.add("故障类型通用，技能匹配中性得分 +20");
            } else {
                Set<String> skillSet = new HashSet<>(Arrays.asList(skills.split(",")));
                if (skillSet.contains(category)) {
                    skillScore = new BigDecimal("40");
                    breakdown.add("技能匹配 " + category + " +40");
                } else {
                    skillScore = BigDecimal.ZERO;
                    breakdown.add("技能不匹配 +0");
                }
            }
            score = score.add(skillScore);

            BigDecimal areaScore;
            String address = order.getServiceAddress() == null ? "" : order.getServiceAddress();
            boolean areaMatched = false;
            for (String area : areas.split(",")) {
                String a = area.trim();
                if (!a.isEmpty() && address.contains(a)) {
                    areaMatched = true;
                    break;
                }
            }
            if (areaMatched) {
                areaScore = new BigDecimal("20");
                breakdown.add("服务区域匹配 +20");
            } else {
                areaScore = new BigDecimal("5");
                breakdown.add("服务区域未匹配 +5");
            }
            score = score.add(areaScore);

            BigDecimal loadScore;
            if (activeInt >= maxOrders) {
                loadScore = BigDecimal.ZERO;
                breakdown.add("当前负载 " + activeInt + "/" + maxOrders + "，已满 +0");
            } else {
                loadScore = BigDecimal.valueOf(20.0 * (1.0 - (double) activeInt / maxOrders)).setScale(1, RoundingMode.HALF_UP);
                breakdown.add("当前负载 " + activeInt + "/" + maxOrders + " +" + loadScore);
            }
            score = score.add(loadScore);

            BigDecimal availScore;
            if (unavailable) {
                availScore = BigDecimal.ZERO;
                breakdown.add("今日不可接单（" + (shift == null ? status : shift) + "） +0");
            } else {
                availScore = new BigDecimal("10");
                breakdown.add("可接单状态 +10");
            }
            score = score.add(availScore);

            BigDecimal ratingScore = rating.multiply(BigDecimal.TEN)
                    .divide(new BigDecimal("5"), 1, RoundingMode.HALF_UP);
            breakdown.add("历史评分 " + rating + " +" + ratingScore);
            score = score.add(ratingScore);
            score = score.setScale(1, RoundingMode.HALF_UP);

            DispatchRecommendVO vo = new DispatchRecommendVO();
            vo.setTechnicianId(u.getId());
            vo.setTechnicianName(u.getNickname());
            vo.setPhone(u.getPhone());
            vo.setSkills(skills);
            vo.setSkillLevel(p == null ? null : p.getSkillLevel());
            vo.setServiceAreas(areas);
            vo.setCurrentStatus(status);
            vo.setRating(rating);
            vo.setActiveOrders(activeInt);
            vo.setMaxOrders(maxOrders);
            vo.setScore(score);
            vo.setBreakdown(breakdown);
            if (unavailable) {
                vo.setSuggestion("今日不可接单（休假/停工/离线）");
            } else if (activeInt >= maxOrders) {
                vo.setSuggestion("负载已满，如确需派单请人工确认");
            } else if (skillScore.compareTo(new BigDecimal("40")) == 0 && areaMatched) {
                vo.setSuggestion("技能与区域双匹配，推荐优先派单（需人工确认）");
            } else {
                vo.setSuggestion("可作为备选，需人工确认后派单");
            }
            result.add(vo);
        }
        result.sort((a, b) -> b.getScore().compareTo(a.getScore()));
        return result;
    }
}
