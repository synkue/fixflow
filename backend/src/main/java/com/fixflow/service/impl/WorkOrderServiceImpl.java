package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.common.PageResult;
import com.fixflow.dto.AssignDTO;
import com.fixflow.dto.PriorityDTO;
import com.fixflow.dto.ReasonDTO;
import com.fixflow.dto.WorkOrderCreateDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.LoginUser;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.BizNoService;
import com.fixflow.service.NotificationService;
import com.fixflow.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkOrderServiceImpl implements WorkOrderService {
    private final WkoOrderMapper orderMapper;
    private final WkoOrderStatusLogMapper statusLogMapper;
    private final WkoOrderAttachmentMapper attachmentMapper;
    private final CusCustomerMapper customerMapper;
    private final AstDeviceMapper deviceMapper;
    private final AstDeviceHistoryMapper deviceHistoryMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final DspDispatchRecordMapper dispatchRecordMapper;
    private final SrvRecordMapper srvRecordMapper;
    private final SrvRecordAttachmentMapper srvAttachmentMapper;
    private final SrvCustomerSignatureMapper signatureMapper;
    private final FinQuoteMapper quoteMapper;
    private final FinQuoteItemMapper quoteItemMapper;
    private final FinPaymentMapper paymentMapper;
    private final FinRefundMapper refundMapper;
    private final AftReviewMapper reviewMapper;
    private final NotificationService notificationService;
    private final BizNoService bizNoService;

    // ------------------------- 查询 -------------------------

    @Override
    public PageResult<Map<String, Object>> page(long current, long size, String keyword, String status, String priority,
                                                Long technicianId, Long customerId, String source,
                                                OffsetDateTime start, OffsetDateTime end, Boolean mine) {
        LoginUser user = SecurityUtils.current();
        LambdaQueryWrapper<WkoOrder> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(WkoOrder::getOrderNo, keyword).or().like(WkoOrder::getContactName, keyword)
                    .or().like(WkoOrder::getContactPhone, keyword).or().like(WkoOrder::getFaultDesc, keyword));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(WkoOrder::getStatus, status);
        }
        if (priority != null && !priority.isBlank()) {
            wrapper.eq(WkoOrder::getPriority, priority);
        }
        if (technicianId != null) {
            wrapper.eq(WkoOrder::getTechnicianId, technicianId);
        }
        if (customerId != null) {
            wrapper.eq(WkoOrder::getCustomerId, customerId);
        }
        if (source != null && !source.isBlank()) {
            wrapper.eq(WkoOrder::getSource, source);
        }
        if (start != null) {
            wrapper.ge(WkoOrder::getCreatedAt, start);
        }
        if (end != null) {
            wrapper.lt(WkoOrder::getCreatedAt, end);
        }
        if (Boolean.TRUE.equals(mine)) {
            wrapper.eq(WkoOrder::getTechnicianId, user.getUserId());
        }
        // 数据权限过滤
        applyDataScope(wrapper, user);
        wrapper.orderByDesc(WkoOrder::getCreatedAt);

        Page<WkoOrder> page = orderMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        List<Map<String, Object>> records = page.getRecords().stream().map(this::toMap).collect(Collectors.toList());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private void applyDataScope(LambdaQueryWrapper<WkoOrder> wrapper, LoginUser user) {
        if (user.isPlatform() || "ALL".equals(user.getDataScope())) {
            return;
        }
        String phone = user.getPhone();
        if (user.isCustomer()) {
            List<Long> customerIds = phone == null ? List.of() :
                    customerMapper.selectList(new LambdaQueryWrapper<CusCustomer>().eq(CusCustomer::getPhone, phone))
                            .stream().map(CusCustomer::getId).toList();
            if (customerIds.isEmpty()) {
                wrapper.apply("1 = 0");
            } else {
                wrapper.and(w -> {
                    w.in(WkoOrder::getCustomerId, customerIds);
                    if (phone != null) {
                        w.or().eq(WkoOrder::getContactPhone, phone);
                    }
                });
            }
            return;
        }
        if ("DEPT".equals(user.getDataScope()) || "DEPT_AND_CHILD".equals(user.getDataScope())) {
            Set<Long> deptIds = new HashSet<>();
            if (user.getDeptId() != null) {
                deptIds.add(user.getDeptId());
                if ("DEPT_AND_CHILD".equals(user.getDataScope())) {
                    List<SysDept> all = deptMapper.selectList(null);
                    Deque<Long> queue = new ArrayDeque<>();
                    queue.add(user.getDeptId());
                    while (!queue.isEmpty()) {
                        Long parent = queue.poll();
                        for (SysDept d : all) {
                            if (parent.equals(d.getParentId()) && deptIds.add(d.getId())) {
                                queue.add(d.getId());
                            }
                        }
                    }
                }
            }
            if (deptIds.isEmpty()) {
                wrapper.and(w -> w.eq(WkoOrder::getTechnicianId, user.getUserId())
                        .or().eq(WkoOrder::getCreatorId, user.getUserId()));
            } else {
                List<Long> deptUserIds = userMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getDeptId, deptIds))
                        .stream().map(SysUser::getId).toList();
                if (deptUserIds.isEmpty()) {
                    wrapper.and(w -> w.eq(WkoOrder::getTechnicianId, user.getUserId())
                            .or().eq(WkoOrder::getCreatorId, user.getUserId()));
                } else {
                    wrapper.and(w -> w.in(WkoOrder::getCreatorId, deptUserIds)
                            .or().eq(WkoOrder::getTechnicianId, user.getUserId()));
                }
            }
            return;
        }
        // SELF 默认范围：本人负责或本人创建的工单
        wrapper.and(w -> w.eq(WkoOrder::getTechnicianId, user.getUserId())
                .or().eq(WkoOrder::getCreatorId, user.getUserId()));
    }

    private Map<String, Object> toMap(WkoOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("customerId", o.getCustomerId());
        CusCustomer c = o.getCustomerId() == null ? null : customerMapper.selectById(o.getCustomerId());
        m.put("customerName", c == null ? null : c.getName());
        m.put("contactName", o.getContactName());
        m.put("contactPhone", o.getContactPhone());
        m.put("deviceId", o.getDeviceId());
        if (o.getDeviceId() != null) {
            AstDevice d = deviceMapper.selectById(o.getDeviceId());
            m.put("deviceName", d == null ? null : d.getName());
        }
        m.put("serviceAddress", o.getServiceAddress());
        m.put("faultCategory", o.getFaultCategory());
        m.put("faultDesc", o.getFaultDesc());
        m.put("priority", o.getPriority());
        m.put("source", o.getSource());
        m.put("appointmentTime", o.getAppointmentTime());
        m.put("technicianId", o.getTechnicianId());
        if (o.getTechnicianId() != null) {
            SysUser t = userMapper.selectById(o.getTechnicianId());
            m.put("technicianName", t == null ? null : t.getNickname());
        }
        m.put("estimatedAmount", o.getEstimatedAmount());
        m.put("actualAmount", o.getActualAmount());
        m.put("status", o.getStatus());
        m.put("statusLabel", OrderStatus.label(o.getStatus()));
        m.put("slaDeadline", o.getSlaDeadline());
        m.put("overdue", o.getSlaDeadline() != null && !OrderStatus.isTerminal(o.getStatus())
                && o.getSlaDeadline().isBefore(OffsetDateTime.now()));
        m.put("completedAt", o.getCompletedAt());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    @Override
    public Map<String, Object> detail(Long id) {
        WkoOrder order = requireVisible(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", toMap(order));
        result.put("orderRaw", order);
        result.put("customer", order.getCustomerId() == null ? null : customerMapper.selectById(order.getCustomerId()));
        result.put("device", order.getDeviceId() == null ? null : deviceMapper.selectById(order.getDeviceId()));
        result.put("technician", order.getTechnicianId() == null ? null : userMapper.selectById(order.getTechnicianId()));
        result.put("statusLogs", statusLogMapper.selectList(new LambdaQueryWrapper<WkoOrderStatusLog>()
                .eq(WkoOrderStatusLog::getOrderId, id).orderByAsc(WkoOrderStatusLog::getCreatedAt)));
        result.put("attachments", attachmentMapper.selectList(new LambdaQueryWrapper<WkoOrderAttachment>()
                .eq(WkoOrderAttachment::getOrderId, id).orderByAsc(WkoOrderAttachment::getCreatedAt)));
        SrvRecord record = srvRecordMapper.selectOne(new LambdaQueryWrapper<SrvRecord>()
                .eq(SrvRecord::getOrderId, id).last("limit 1"));
        result.put("serviceRecord", record);
        result.put("serviceAttachments", srvAttachmentMapper.selectList(new LambdaQueryWrapper<SrvRecordAttachment>()
                .eq(SrvRecordAttachment::getOrderId, id).orderByAsc(SrvRecordAttachment::getCreatedAt)));
        result.put("signature", signatureMapper.selectOne(new LambdaQueryWrapper<SrvCustomerSignature>()
                .eq(SrvCustomerSignature::getOrderId, id).last("limit 1")));
        List<FinQuote> quotes = quoteMapper.selectList(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, id).orderByDesc(FinQuote::getVersion));
        result.put("quotes", quotes);
        if (!quotes.isEmpty()) {
            result.put("latestQuoteItems", quoteItemMapper.selectList(new LambdaQueryWrapper<FinQuoteItem>()
                    .eq(FinQuoteItem::getQuoteId, quotes.get(0).getId())));
        }
        result.put("payments", paymentMapper.selectList(new LambdaQueryWrapper<FinPayment>()
                .eq(FinPayment::getOrderId, id).orderByDesc(FinPayment::getCreatedAt)));
        result.put("refunds", refundMapper.selectList(new LambdaQueryWrapper<FinRefund>()
                .eq(FinRefund::getOrderId, id).orderByDesc(FinRefund::getCreatedAt)));
        result.put("review", reviewMapper.selectOne(new LambdaQueryWrapper<AftReview>()
                .eq(AftReview::getOrderId, id).last("limit 1")));
        result.put("dispatchRecords", dispatchRecordMapper.selectList(new LambdaQueryWrapper<DspDispatchRecord>()
                .eq(DspDispatchRecord::getOrderId, id).orderByDesc(DspDispatchRecord::getCreatedAt)));
        BigDecimal paid = paymentMapper.sumPaidByOrder(id);
        BigDecimal refunded = refundMapper.sumRefundedByOrder(id);
        result.put("paidAmount", paid);
        result.put("refundedAmount", refunded);
        return result;
    }

    @Override
    public WkoOrder requireVisible(Long id) {
        WkoOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        LoginUser user = SecurityUtils.current();
        if (user.isPlatform() || "ALL".equals(user.getDataScope())) {
            return order;
        }
        if (user.isCustomer()) {
            boolean owner = user.getPhone() != null && (user.getPhone().equals(order.getContactPhone())
                    || (order.getCustomerId() != null && customerMapper.selectById(order.getCustomerId()) != null
                    && user.getPhone().equals(customerMapper.selectById(order.getCustomerId()).getPhone())));
            if (!owner) {
                throw BizException.forbidden("无权查看该工单");
            }
            return order;
        }
        if ("SELF".equals(user.getDataScope())) {
            if (!user.getUserId().equals(order.getTechnicianId()) && !user.getUserId().equals(order.getCreatorId())) {
                throw BizException.forbidden("无权查看该工单");
            }
            return order;
        }
        // DEPT / DEPT_AND_CHILD：校验创建人是否在数据范围内
        LambdaQueryWrapper<WkoOrder> check = new LambdaQueryWrapper<WkoOrder>().eq(WkoOrder::getId, id);
        applyDataScope(check, user);
        Long count = orderMapper.selectCount(check);
        if (count == null || count == 0) {
            throw BizException.forbidden("无权查看该工单");
        }
        return order;
    }

    // ------------------------- 创建 -------------------------

    @Override
    @Transactional
    public Long create(WorkOrderCreateDTO dto) {
        LoginUser user = SecurityUtils.current();
        if (user.isCustomer()) {
            throw BizException.forbidden("客户账号不能直接创建工单，请使用在线报修");
        }
        CusCustomer customer = null;
        if (dto.customerId() != null) {
            customer = customerMapper.selectById(dto.customerId());
            if (customer == null) {
                throw new BizException(400, "客户不存在");
            }
        }
        AstDevice device = null;
        if (dto.deviceId() != null) {
            device = deviceMapper.selectById(dto.deviceId());
            if (device == null) {
                throw new BizException(400, "设备不存在");
            }
            if (customer != null && !customer.getId().equals(device.getCustomerId())) {
                throw new BizException(400, "所选设备不属于该客户");
            }
            if (customer == null) {
                customer = customerMapper.selectById(device.getCustomerId());
            }
        }
        String phone = dto.contactPhone() != null && !dto.contactPhone().isBlank() ? dto.contactPhone().trim()
                : (customer != null ? customer.getPhone() : null);
        if (customer == null && phone != null) {
            customer = customerMapper.selectOne(new LambdaQueryWrapper<CusCustomer>()
                    .eq(CusCustomer::getPhone, phone).last("limit 1"));
        }
        if (customer == null) {
            throw new BizException(400, "请选择客户，或填写可匹配到客户档案的联系电话");
        }
        String contactName = dto.contactName() != null && !dto.contactName().isBlank() ? dto.contactName()
                : (customer.getContactName() != null && !customer.getContactName().isBlank() ? customer.getContactName() : customer.getName());
        String address = dto.serviceAddress() != null && !dto.serviceAddress().isBlank() ? dto.serviceAddress()
                : (device != null && device.getLocation() != null ? device.getLocation() : customer.getAddress());
        String priority = normalizePriority(dto.priority());
        OffsetDateTime now = OffsetDateTime.now();

        WkoOrder order = new WkoOrder();
        order.setOrderNo(bizNoService.next("WO", 4));
        order.setCustomerId(customer.getId());
        order.setContactName(contactName);
        order.setContactPhone(phone);
        order.setDeviceId(device == null ? null : device.getId());
        order.setServiceAddress(address);
        order.setFaultCategory(dto.faultCategory());
        order.setFaultDesc(dto.faultDesc());
        order.setPriority(priority);
        order.setSource(dto.source() == null || dto.source().isBlank() ? "PHONE" : dto.source());
        order.setAppointmentTime(dto.appointmentTime());
        order.setCreatorId(user.getUserId());
        order.setEstimatedAmount(dto.estimatedAmount());
        order.setStatus(OrderStatus.PENDING_AUDIT);
        order.setSlaDeadline(computeSla(priority, now));
        order.setQueryToken(UUID.randomUUID().toString().replace("-", ""));
        order.setReviewInvited(0);
        orderMapper.insert(order);
        insertLog(order.getId(), null, OrderStatus.PENDING_AUDIT, "创建工单");
        notificationService.sendToRoles(List.of("ADMIN", "BOSS", "SUPERVISOR", "DISPATCHER"),
                "新工单待审核 " + order.getOrderNo(), "工单 " + order.getOrderNo() + " 已创建，等待审核派单。",
                "ORDER", "ORDER", order.getId());
        return order.getId();
    }

    private String normalizePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return "NORMAL";
        }
        if (!List.of("LOW", "NORMAL", "HIGH", "URGENT").contains(priority)) {
            throw new BizException(400, "无效的优先级");
        }
        return priority;
    }

    private OffsetDateTime computeSla(String priority, OffsetDateTime from) {
        return switch (priority) {
            case "URGENT" -> from.plusHours(2);
            case "HIGH" -> from.plusHours(4);
            case "LOW" -> from.plusHours(48);
            default -> from.plusHours(24);
        };
    }

    @Override
    public void updateInfo(Long id, WorkOrderCreateDTO dto) {
        WkoOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!OrderStatus.PENDING_AUDIT.equals(order.getStatus()) && !OrderStatus.PENDING_DISPATCH.equals(order.getStatus())) {
            throw new BizException(400, "当前状态不允许修改工单信息");
        }
        if (dto.customerId() != null) {
            if (customerMapper.selectById(dto.customerId()) == null) {
                throw new BizException(400, "客户不存在");
            }
            order.setCustomerId(dto.customerId());
        }
        order.setContactName(dto.contactName());
        order.setContactPhone(dto.contactPhone());
        if (dto.deviceId() != null) {
            AstDevice device = deviceMapper.selectById(dto.deviceId());
            if (device == null) {
                throw new BizException(400, "设备不存在");
            }
            order.setDeviceId(dto.deviceId());
        }
        order.setServiceAddress(dto.serviceAddress());
        order.setFaultCategory(dto.faultCategory());
        order.setFaultDesc(dto.faultDesc());
        if (dto.priority() != null && !dto.priority().isBlank()) {
            order.setPriority(normalizePriority(dto.priority()));
        }
        order.setAppointmentTime(dto.appointmentTime());
        order.setEstimatedAmount(dto.estimatedAmount());
        orderMapper.updateById(order);
    }

    // ------------------------- 状态流转 -------------------------

    private WkoOrder loadOrder(Long id) {
        WkoOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        return order;
    }

    private void assertStatus(WkoOrder order, String... allowed) {
        for (String s : allowed) {
            if (s.equals(order.getStatus())) {
                return;
            }
        }
        throw new BizException(400, "当前工单状态为【" + OrderStatus.label(order.getStatus()) + "】，不允许执行该操作");
    }

    private void assertTechnicianOwns(WkoOrder order) {
        LoginUser user = SecurityUtils.current();
        boolean isStaff = user.hasRole("ADMIN") || user.hasRole("BOSS") || user.hasRole("SUPERVISOR") || user.hasRole("DISPATCHER");
        if (!isStaff && user.getRoles() != null && user.getRoles().contains("TECHNICIAN")
                && !user.getUserId().equals(order.getTechnicianId())) {
            throw BizException.forbidden("只能操作分配给自己的工单");
        }
    }

    private void doTransition(WkoOrder order, String target, String reason, Consumer<LambdaUpdateWrapper<WkoOrder>> extraSets) {
        String from = order.getStatus();
        LambdaUpdateWrapper<WkoOrder> uw = new LambdaUpdateWrapper<WkoOrder>()
                .eq(WkoOrder::getId, order.getId())
                .eq(WkoOrder::getStatus, from)
                .set(WkoOrder::getStatus, target)
                .set(WkoOrder::getUpdatedAt, OffsetDateTime.now());
        if (extraSets != null) {
            extraSets.accept(uw);
        }
        int rows = orderMapper.update(null, uw);
        if (rows == 0) {
            throw BizException.conflict("工单状态已发生变化，请刷新后重试");
        }
        order.setStatus(target);
        insertLog(order.getId(), from, target, reason);
    }

    private void insertLog(Long orderId, String from, String to, String reason) {
        WkoOrderStatusLog log = new WkoOrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setReason(reason);
        LoginUser user = SecurityUtils.currentOrNull();
        if (user != null) {
            log.setOperatorId(user.getUserId());
            log.setOperatorName(user.getNickname());
        } else {
            log.setOperatorName("系统");
        }
        statusLogMapper.insert(log);
    }

    @Override
    @Transactional
    public void audit(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_AUDIT);
        doTransition(order, OrderStatus.PENDING_DISPATCH, "审核通过，进入派单队列", null);
        notificationService.sendToRoles(List.of("DISPATCHER", "SUPERVISOR", "ADMIN"),
                "工单待派单 " + order.getOrderNo(), "工单 " + order.getOrderNo() + " 已审核通过，请安排技术人员。",
                "ORDER", "ORDER", order.getId());
    }

    private SysUser validateTechnician(Long technicianId) {
        SysUser tech = userMapper.selectById(technicianId);
        if (tech == null || tech.getStatus() == null || tech.getStatus() != 1) {
            throw new BizException(400, "技术人员不存在或已禁用");
        }
        return tech;
    }

    @Override
    @Transactional
    public void assign(Long id, AssignDTO dto) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_DISPATCH);
        SysUser tech = validateTechnician(dto.technicianId());
        doTransition(order, OrderStatus.PENDING_ACCEPT, "派单给 " + tech.getNickname() + (dto.reason() == null ? "" : "：" + dto.reason()),
                uw -> uw.set(WkoOrder::getTechnicianId, tech.getId()));
        order.setTechnicianId(tech.getId());
        DspDispatchRecord record = new DspDispatchRecord();
        record.setOrderId(id);
        record.setTechnicianId(tech.getId());
        record.setMode(dto.mode() == null || dto.mode().isBlank() ? "MANUAL" : dto.mode());
        record.setReason(dto.reason());
        record.setOperatorId(SecurityUtils.userId());
        dispatchRecordMapper.insert(record);
        notificationService.send(tech.getId(), "新派工单 " + order.getOrderNo(),
                "工单 " + order.getOrderNo() + " 已派给您，请及时接单。", "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void accept(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_ACCEPT);
        assertTechnicianOwns(order);
        if (order.getTechnicianId() == null) {
            throw new BizException(400, "工单尚未指派技术人员");
        }
        doTransition(order, OrderStatus.ACCEPTED, "技术人员接单", null);
        notificationService.sendToRoles(List.of("DISPATCHER", "SUPERVISOR", "ADMIN"),
                "工单已接单 " + order.getOrderNo(), "技术人员已接受工单 " + order.getOrderNo() + "。",
                "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void reject(Long id, ReasonDTO dto) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_ACCEPT);
        assertTechnicianOwns(order);
        doTransition(order, OrderStatus.PENDING_DISPATCH, "拒单：" + dto.reason(),
                uw -> uw.set(WkoOrder::getTechnicianId, null).set(WkoOrder::getRejectReason, dto.reason()));
        notificationService.sendToRoles(List.of("DISPATCHER", "SUPERVISOR", "ADMIN"),
                "工单被拒单 " + order.getOrderNo(), "工单 " + order.getOrderNo() + " 被拒绝：" + dto.reason() + "，请重新派单。",
                "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void reassign(Long id, AssignDTO dto) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_ACCEPT, OrderStatus.ACCEPTED, OrderStatus.PENDING_VISIT);
        SysUser tech = validateTechnician(dto.technicianId());
        doTransition(order, OrderStatus.PENDING_ACCEPT, "转派给 " + tech.getNickname() + (dto.reason() == null ? "" : "：" + dto.reason()),
                uw -> uw.set(WkoOrder::getTechnicianId, tech.getId()));
        order.setTechnicianId(tech.getId());
        DspDispatchRecord record = new DspDispatchRecord();
        record.setOrderId(id);
        record.setTechnicianId(tech.getId());
        record.setMode("REASSIGN");
        record.setReason(dto.reason());
        record.setOperatorId(SecurityUtils.userId());
        dispatchRecordMapper.insert(record);
        notificationService.send(tech.getId(), "工单转派通知 " + order.getOrderNo(),
                "工单 " + order.getOrderNo() + " 已转派给您，请及时接单。", "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void depart(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.ACCEPTED);
        assertTechnicianOwns(order);
        doTransition(order, OrderStatus.PENDING_VISIT, "已出发前往客户现场", null);
    }

    @Override
    @Transactional
    public void arrive(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_VISIT, OrderStatus.ACCEPTED);
        assertTechnicianOwns(order);
        OffsetDateTime now = OffsetDateTime.now();
        doTransition(order, OrderStatus.IN_SERVICE, "到达现场签到，开始服务", null);
        SrvRecord record = srvRecordMapper.selectOne(new LambdaQueryWrapper<SrvRecord>()
                .eq(SrvRecord::getOrderId, id).last("limit 1"));
        if (record == null) {
            record = new SrvRecord();
            record.setOrderId(id);
            record.setTechnicianId(order.getTechnicianId() == null ? SecurityUtils.userId() : order.getTechnicianId());
            record.setArrivalAt(now);
            record.setStartAt(now);
            srvRecordMapper.insert(record);
        } else if (record.getArrivalAt() == null) {
            record.setArrivalAt(now);
            if (record.getStartAt() == null) {
                record.setStartAt(now);
            }
            srvRecordMapper.updateById(record);
        }
    }

    @Override
    @Transactional
    public void requestQuote(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.IN_SERVICE);
        assertTechnicianOwns(order);
        doTransition(order, OrderStatus.PENDING_QUOTE, "维修检测完成，提交报价", null);
    }

    @Override
    @Transactional
    public void submitReview(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.IN_SERVICE);
        assertTechnicianOwns(order);
        doTransition(order, OrderStatus.PENDING_REVIEW, "维修完成，提交复核", null);
        notificationService.sendToRoles(List.of("SUPERVISOR", "ADMIN"),
                "工单待复核 " + order.getOrderNo(), "工单 " + order.getOrderNo() + " 已提交复核，请确认服务结果。",
                "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void approveReview(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_REVIEW);
        doTransition(order, OrderStatus.PENDING_PAYMENT, "复核通过，进入收款环节", null);
    }

    @Override
    @Transactional
    public void complete(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_PAYMENT);
        BigDecimal payable = payableAmount(order.getId());
        BigDecimal paid = paymentMapper.sumPaidByOrder(id).subtract(refundMapper.sumRefundedByOrder(id));
        if (paid.compareTo(payable) < 0) {
            throw new BizException(400, "尚有未收款金额 " + payable.subtract(paid) + " 元，收齐款项后方可完成工单");
        }
        OffsetDateTime now = OffsetDateTime.now();
        doTransition(order, OrderStatus.COMPLETED, "款项已结清，工单完成", uw -> uw
                .set(WkoOrder::getCompletedAt, now)
                .set(WkoOrder::getActualAmount, payable)
                .set(WkoOrder::getReviewInvited, 1));
        order.setCompletedAt(now);
        order.setActualAmount(payable);
        // 写入设备维修历史并恢复设备状态
        if (order.getDeviceId() != null) {
            SrvRecord record = srvRecordMapper.selectOne(new LambdaQueryWrapper<SrvRecord>()
                    .eq(SrvRecord::getOrderId, id).last("limit 1"));
            AstDeviceHistory history = new AstDeviceHistory();
            history.setDeviceId(order.getDeviceId());
            history.setOrderId(id);
            history.setType("REPAIR");
            history.setTechnicianId(order.getTechnicianId());
            history.setOccurredAt(now);
            String summary = record != null && record.getResult() != null && !record.getResult().isBlank()
                    ? record.getResult() : order.getFaultDesc();
            history.setSummary(summary != null && summary.length() > 480 ? summary.substring(0, 480) : summary);
            deviceHistoryMapper.insert(history);
            AstDevice device = deviceMapper.selectById(order.getDeviceId());
            if (device != null && !"SCRAPPED".equals(device.getStatus())) {
                device.setStatus("NORMAL");
                deviceMapper.updateById(device);
            }
        }
        // 评价邀请：通知同手机号的客户账号
        if (order.getContactPhone() != null) {
            List<SysUser> customers = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getPhone, order.getContactPhone()).eq(SysUser::getStatus, 1));
            for (SysUser u : customers) {
                notificationService.send(u.getId(), "服务完成，邀请您评价 " + order.getOrderNo(),
                        "工单 " + order.getOrderNo() + " 已完成，欢迎对本次服务进行评价。", "ORDER", "ORDER", order.getId());
            }
        }
        notificationService.sendToRoles(List.of("FINANCE", "ADMIN", "BOSS"),
                "工单已完成 " + order.getOrderNo(), "工单 " + order.getOrderNo() + " 已完成并结清款项。",
                "ORDER", "ORDER", order.getId());
    }

    private BigDecimal payableAmount(Long orderId) {
        FinQuote quote = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, orderId).eq(FinQuote::getStatus, "CONFIRMED")
                .orderByDesc(FinQuote::getVersion).last("limit 1"));
        return quote == null ? BigDecimal.ZERO : quote.getTotalAmount();
    }

    @Override
    @Transactional
    public void close(Long id) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.COMPLETED);
        doTransition(order, OrderStatus.CLOSED, "工单归档关闭", uw -> uw.set(WkoOrder::getClosedAt, OffsetDateTime.now()));
    }

    @Override
    @Transactional
    public void cancel(Long id, ReasonDTO dto) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.PENDING_AUDIT, OrderStatus.PENDING_DISPATCH, OrderStatus.PENDING_ACCEPT,
                OrderStatus.ACCEPTED, OrderStatus.PENDING_VISIT);
        doTransition(order, OrderStatus.CANCELLED, "撤销工单：" + dto.reason(),
                uw -> uw.set(WkoOrder::getCancelReason, dto.reason()));
        if (order.getTechnicianId() != null) {
            notificationService.send(order.getTechnicianId(), "工单已撤销 " + order.getOrderNo(),
                    "工单 " + order.getOrderNo() + " 已撤销：" + dto.reason(), "ORDER", "ORDER", order.getId());
        }
    }

    @Override
    @Transactional
    public void reopen(Long id, ReasonDTO dto) {
        WkoOrder order = loadOrder(id);
        assertStatus(order, OrderStatus.COMPLETED, OrderStatus.CLOSED, OrderStatus.CANCELLED);
        String from = order.getStatus();
        LambdaUpdateWrapper<WkoOrder> uw = new LambdaUpdateWrapper<WkoOrder>()
                .eq(WkoOrder::getId, id).eq(WkoOrder::getStatus, from)
                .set(WkoOrder::getStatus, OrderStatus.PENDING_DISPATCH)
                .set(WkoOrder::getTechnicianId, null)
                .set(WkoOrder::getCompletedAt, null)
                .set(WkoOrder::getClosedAt, null)
                .set(WkoOrder::getCancelReason, null)
                .set(WkoOrder::getUpdatedAt, OffsetDateTime.now());
        if (orderMapper.update(null, uw) == 0) {
            throw BizException.conflict("工单状态已发生变化，请刷新后重试");
        }
        insertLog(id, from, OrderStatus.PENDING_DISPATCH, "重开工单：" + dto.reason());
        notificationService.sendToRoles(List.of("DISPATCHER", "SUPERVISOR", "ADMIN"),
                "工单已重开 " + order.getOrderNo(), "工单 " + order.getOrderNo() + " 已重开：" + dto.reason(),
                "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void updatePriority(Long id, PriorityDTO dto) {
        WkoOrder order = loadOrder(id);
        if (OrderStatus.isTerminal(order.getStatus())) {
            throw new BizException(400, "已结束的工单不能调整优先级");
        }
        String priority = normalizePriority(dto.priority());
        order.setPriority(priority);
        order.setSlaDeadline(computeSla(priority, order.getCreatedAt() == null ? OffsetDateTime.now() : order.getCreatedAt()));
        orderMapper.updateById(order);
        insertLog(id, order.getStatus(), order.getStatus(), "调整优先级为 " + priority);
    }

    @Override
    @Transactional
    public void systemTransition(Long orderId, String expectedFrom, String expectedTo, String reason) {
        WkoOrder order = loadOrder(orderId);
        if (!expectedFrom.equals(order.getStatus())) {
            throw BizException.conflict("工单当前状态为【" + OrderStatus.label(order.getStatus()) + "】，无法流转到【"
                    + OrderStatus.label(expectedTo) + "】");
        }
        doTransition(order, expectedTo, reason, null);
    }

    @Override
    @Transactional
    public Long createMaintenanceOrder(Long customerId, Long deviceId, String title, String remark) {
        CusCustomer customer = customerMapper.selectById(customerId);
        if (customer == null) {
            throw new BizException(400, "合同客户不存在");
        }
        AstDevice device = deviceId == null ? null : deviceMapper.selectById(deviceId);
        OffsetDateTime now = OffsetDateTime.now();
        WkoOrder order = new WkoOrder();
        order.setOrderNo(bizNoService.next("WO", 4));
        order.setCustomerId(customerId);
        order.setContactName(customer.getContactName() != null ? customer.getContactName() : customer.getName());
        order.setContactPhone(customer.getPhone());
        order.setDeviceId(deviceId);
        order.setServiceAddress(device != null && device.getLocation() != null ? device.getLocation() : customer.getAddress());
        order.setFaultCategory("MAINTENANCE");
        order.setFaultDesc(title + (remark == null || remark.isBlank() ? "" : "：" + remark));
        order.setPriority("NORMAL");
        order.setSource("CONTRACT");
        order.setStatus(OrderStatus.PENDING_DISPATCH);
        order.setSlaDeadline(computeSla("NORMAL", now));
        order.setQueryToken(UUID.randomUUID().toString().replace("-", ""));
        order.setReviewInvited(0);
        orderMapper.insert(order);
        insertLog(order.getId(), null, OrderStatus.PENDING_DISPATCH, "合同保养计划自动生成工单");
        notificationService.sendToRoles(List.of("DISPATCHER", "SUPERVISOR", "ADMIN"),
                "保养工单待派单 " + order.getOrderNo(), "合同客户 " + customer.getName() + " 的保养任务已自动生成工单。",
                "ORDER", "ORDER", order.getId());
        return order.getId();
    }
}
