package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.common.PageResult;
import com.fixflow.dto.ComplaintDTO;
import com.fixflow.dto.ComplaintHandleDTO;
import com.fixflow.dto.FollowUpDTO;
import com.fixflow.dto.ReviewDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.LoginUser;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.AfterSaleService;
import com.fixflow.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AfterSaleServiceImpl implements AfterSaleService {
    private final AftReviewMapper reviewMapper;
    private final AftComplaintMapper complaintMapper;
    private final AftFollowUpMapper followUpMapper;
    private final WkoOrderMapper orderMapper;
    private final CusCustomerMapper customerMapper;
    private final SysUserMapper userMapper;
    private final DspTechnicianProfileMapper profileMapper;
    private final NotificationService notificationService;

    @Override
    public PageResult<Map<String, Object>> reviews(long current, long size, Long technicianId, Integer minRating, Long orderId) {
        LoginUser user = SecurityUtils.current();
        LambdaQueryWrapper<AftReview> wrapper = new LambdaQueryWrapper<AftReview>().orderByDesc(AftReview::getCreatedAt);
        if (technicianId != null) {
            wrapper.eq(AftReview::getTechnicianId, technicianId);
        }
        if (minRating != null) {
            wrapper.ge(AftReview::getRatingOverall, minRating);
        }
        if (orderId != null) {
            wrapper.eq(AftReview::getOrderId, orderId);
        }
        if (user.isCustomer()) {
            List<Long> orderIds = ownOrderIds(user);
            if (orderIds.isEmpty()) {
                return PageResult.of(List.of(), 0, current, size);
            }
            wrapper.in(AftReview::getOrderId, orderIds);
        }
        Page<AftReview> page = reviewMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (AftReview r : page.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("orderId", r.getOrderId());
            WkoOrder order = orderMapper.selectById(r.getOrderId());
            m.put("orderNo", order == null ? null : order.getOrderNo());
            CusCustomer customer = r.getCustomerId() == null ? null : customerMapper.selectById(r.getCustomerId());
            m.put("customerName", customer == null ? null : customer.getName());
            m.put("technicianId", r.getTechnicianId());
            SysUser tech = r.getTechnicianId() == null ? null : userMapper.selectById(r.getTechnicianId());
            m.put("technicianName", tech == null ? null : tech.getNickname());
            m.put("ratingOverall", r.getRatingOverall());
            m.put("ratingAttitude", r.getRatingAttitude());
            m.put("ratingQuality", r.getRatingQuality());
            m.put("ratingSpeed", r.getRatingSpeed());
            m.put("content", r.getContent());
            m.put("createdAt", r.getCreatedAt());
            records.add(m);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private List<Long> ownOrderIds(LoginUser user) {
        if (user.getPhone() == null) {
            return List.of();
        }
        List<Long> customerIds = customerMapper.selectList(new LambdaQueryWrapper<CusCustomer>()
                .eq(CusCustomer::getPhone, user.getPhone())).stream().map(CusCustomer::getId).toList();
        LambdaQueryWrapper<WkoOrder> ow = new LambdaQueryWrapper<WkoOrder>().select(WkoOrder::getId)
                .and(w -> {
                    w.eq(WkoOrder::getContactPhone, user.getPhone());
                    if (!customerIds.isEmpty()) {
                        w.or().in(WkoOrder::getCustomerId, customerIds);
                    }
                });
        return orderMapper.selectList(ow).stream().map(WkoOrder::getId).toList();
    }

    @Override
    public Map<String, Object> reviewStats() {
        List<AftReview> all = reviewMapper.selectList(null);
        Map<String, Object> result = new LinkedHashMap<>();
        long count = all.size();
        result.put("count", count);
        if (count == 0) {
            result.put("avgOverall", BigDecimal.ZERO);
            result.put("avgAttitude", BigDecimal.ZERO);
            result.put("avgQuality", BigDecimal.ZERO);
            result.put("avgSpeed", BigDecimal.ZERO);
            result.put("goodRate", BigDecimal.ZERO);
            result.put("distribution", List.of(0, 0, 0, 0, 0));
            return result;
        }
        BigDecimal overall = BigDecimal.ZERO;
        BigDecimal attitude = BigDecimal.ZERO;
        BigDecimal quality = BigDecimal.ZERO;
        BigDecimal speed = BigDecimal.ZERO;
        long good = 0;
        int[] dist = new int[6];
        for (AftReview r : all) {
            overall = overall.add(BigDecimal.valueOf(r.getRatingOverall()));
            attitude = attitude.add(BigDecimal.valueOf(r.getRatingAttitude()));
            quality = quality.add(BigDecimal.valueOf(r.getRatingQuality()));
            speed = speed.add(BigDecimal.valueOf(r.getRatingSpeed()));
            if (r.getRatingOverall() >= 4) {
                good++;
            }
            dist[r.getRatingOverall()]++;
        }
        BigDecimal n = BigDecimal.valueOf(count);
        result.put("avgOverall", overall.divide(n, 2, RoundingMode.HALF_UP));
        result.put("avgAttitude", attitude.divide(n, 2, RoundingMode.HALF_UP));
        result.put("avgQuality", quality.divide(n, 2, RoundingMode.HALF_UP));
        result.put("avgSpeed", speed.divide(n, 2, RoundingMode.HALF_UP));
        result.put("goodRate", BigDecimal.valueOf(good * 100.0 / count).setScale(1, RoundingMode.HALF_UP));
        result.put("distribution", List.of(dist[1], dist[2], dist[3], dist[4], dist[5]));
        return result;
    }

    @Override
    @Transactional
    public AftReview createReview(ReviewDTO dto) {
        WkoOrder order = orderMapper.selectById(dto.orderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!List.of(OrderStatus.COMPLETED, OrderStatus.CLOSED).contains(order.getStatus())) {
            throw new BizException(400, "工单完成后才能评价");
        }
        LoginUser user = SecurityUtils.current();
        if (user.isCustomer()) {
            boolean owner = user.getPhone() != null && (user.getPhone().equals(order.getContactPhone())
                    || (order.getCustomerId() != null && customerMapper.selectById(order.getCustomerId()) != null
                    && user.getPhone().equals(customerMapper.selectById(order.getCustomerId()).getPhone())));
            if (!owner) {
                throw BizException.forbidden("只能评价自己的工单");
            }
        }
        Long exists = reviewMapper.selectCount(new LambdaQueryWrapper<AftReview>().eq(AftReview::getOrderId, order.getId()));
        if (exists != null && exists > 0) {
            throw BizException.conflict("该工单已评价，请勿重复提交");
        }
        AftReview review = new AftReview();
        review.setOrderId(order.getId());
        review.setCustomerId(order.getCustomerId());
        review.setTechnicianId(order.getTechnicianId());
        review.setRatingOverall(dto.ratingOverall());
        review.setRatingAttitude(dto.ratingAttitude() == null ? dto.ratingOverall() : dto.ratingAttitude());
        review.setRatingQuality(dto.ratingQuality() == null ? dto.ratingOverall() : dto.ratingQuality());
        review.setRatingSpeed(dto.ratingSpeed() == null ? dto.ratingOverall() : dto.ratingSpeed());
        review.setContent(dto.content());
        reviewMapper.insert(review);

        // 更新技师统计（评分与完成工单数）
        if (order.getTechnicianId() != null) {
            refreshTechnicianStats(order.getTechnicianId());
            notificationService.send(order.getTechnicianId(), "收到新评价（" + dto.ratingOverall() + " 星）",
                    "工单 " + order.getOrderNo() + " 收到客户评价：" + (dto.content() == null ? "无文字留言" : dto.content()),
                    "ORDER", "ORDER", order.getId());
        }
        notificationService.sendToAdmins("工单收到客户评价 " + order.getOrderNo(),
                "客户对工单 " + order.getOrderNo() + " 评分 " + dto.ratingOverall() + " 星。", "ORDER", "ORDER", order.getId());
        return review;
    }

    private void refreshTechnicianStats(Long technicianId) {
        DspTechnicianProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<DspTechnicianProfile>()
                .eq(DspTechnicianProfile::getUserId, technicianId).last("limit 1"));
        if (profile == null) {
            return;
        }
        List<AftReview> reviews = reviewMapper.selectList(new LambdaQueryWrapper<AftReview>()
                .eq(AftReview::getTechnicianId, technicianId));
        if (!reviews.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (AftReview r : reviews) {
                sum = sum.add(BigDecimal.valueOf(r.getRatingOverall()));
            }
            profile.setRating(sum.divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP));
        }
        long completed = orderMapper.selectCount(new LambdaQueryWrapper<WkoOrder>()
                .eq(WkoOrder::getTechnicianId, technicianId)
                .in(WkoOrder::getStatus, List.of(OrderStatus.COMPLETED, OrderStatus.CLOSED)));
        profile.setCompletedOrders((int) completed);
        profileMapper.updateById(profile);
    }

    @Override
    public PageResult<AftComplaint> complaints(long current, long size, String status, String keyword) {
        LambdaQueryWrapper<AftComplaint> wrapper = new LambdaQueryWrapper<AftComplaint>().orderByDesc(AftComplaint::getCreatedAt);
        if (status != null && !status.isBlank()) {
            wrapper.eq(AftComplaint::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(AftComplaint::getTitle, keyword).or().like(AftComplaint::getContent, keyword));
        }
        LoginUser user = SecurityUtils.current();
        if (user.isCustomer()) {
            List<Long> orderIds = ownOrderIds(user);
            if (orderIds.isEmpty()) {
                return PageResult.of(List.of(), 0, current, size);
            }
            wrapper.in(AftComplaint::getOrderId, orderIds);
        }
        Page<AftComplaint> page = complaintMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public AftComplaint createComplaint(ComplaintDTO dto) {
        LoginUser user = SecurityUtils.current();
        WkoOrder order = null;
        if (dto.orderId() != null) {
            order = orderMapper.selectById(dto.orderId());
            if (order == null) {
                throw new BizException(400, "关联工单不存在");
            }
            if (user.isCustomer()) {
                boolean owner = user.getPhone() != null && (user.getPhone().equals(order.getContactPhone())
                        || (order.getCustomerId() != null && customerMapper.selectById(order.getCustomerId()) != null
                        && user.getPhone().equals(customerMapper.selectById(order.getCustomerId()).getPhone())));
                if (!owner) {
                    throw BizException.forbidden("只能对自己的工单进行投诉");
                }
            }
        }
        AftComplaint complaint = new AftComplaint();
        complaint.setOrderId(dto.orderId());
        complaint.setCustomerId(dto.customerId() != null ? dto.customerId() : (order == null ? null : order.getCustomerId()));
        complaint.setTitle(dto.title());
        complaint.setContent(dto.content());
        complaint.setStatus("OPEN");
        complaintMapper.insert(complaint);
        notificationService.sendToRoles(List.of("CUSTOMER_SERVICE", "ADMIN", "BOSS", "SUPERVISOR"),
                "新增客户投诉：" + dto.title(), dto.content(), "SYSTEM", "COMPLAINT", complaint.getId());
        return complaint;
    }

    @Override
    public void handleComplaint(Long id, ComplaintHandleDTO dto) {
        AftComplaint complaint = complaintMapper.selectById(id);
        if (complaint == null) {
            throw BizException.notFound("投诉记录不存在");
        }
        if (!List.of("PROCESSING", "RESOLVED", "CLOSED").contains(dto.status())) {
            throw new BizException(400, "无效的处理状态");
        }
        complaint.setStatus(dto.status());
        complaint.setHandlerId(SecurityUtils.userId());
        complaint.setHandleResult(dto.handleResult());
        complaint.setHandledAt(OffsetDateTime.now());
        complaintMapper.updateById(complaint);
        if (complaint.getOrderId() != null) {
            WkoOrder order = orderMapper.selectById(complaint.getOrderId());
            if (order != null && order.getContactPhone() != null) {
                for (SysUser u : userMapper.selectList(new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhone, order.getContactPhone()))) {
                    notificationService.send(u.getId(), "投诉处理进展：" + complaint.getTitle(),
                            "您的投诉已更新为 " + dto.status() + "：" + dto.handleResult(), "SYSTEM", "COMPLAINT", complaint.getId());
                }
            }
        }
    }

    @Override
    public PageResult<AftFollowUp> followUps(long current, long size, Long orderId) {
        LambdaQueryWrapper<AftFollowUp> wrapper = new LambdaQueryWrapper<AftFollowUp>().orderByDesc(AftFollowUp::getFollowedAt);
        if (orderId != null) {
            wrapper.eq(AftFollowUp::getOrderId, orderId);
        }
        Page<AftFollowUp> page = followUpMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public AftFollowUp createFollowUp(FollowUpDTO dto) {
        WkoOrder order = dto.orderId() == null ? null : orderMapper.selectById(dto.orderId());
        if (dto.orderId() != null && order == null) {
            throw new BizException(400, "关联工单不存在");
        }
        AftFollowUp followUp = new AftFollowUp();
        followUp.setOrderId(dto.orderId());
        followUp.setCustomerId(dto.customerId() != null ? dto.customerId() : (order == null ? null : order.getCustomerId()));
        followUp.setMethod(dto.method() == null || dto.method().isBlank() ? "PHONE" : dto.method());
        followUp.setContent(dto.content());
        followUp.setSatisfaction(dto.satisfaction());
        followUp.setFollowBy(SecurityUtils.userId());
        followUp.setFollowByName(SecurityUtils.current().getNickname());
        followUp.setFollowedAt(OffsetDateTime.now());
        followUpMapper.insert(followUp);
        return followUp;
    }
}
