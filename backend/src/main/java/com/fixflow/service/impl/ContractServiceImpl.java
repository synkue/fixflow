package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.common.PageResult;
import com.fixflow.dto.ContractDTO;
import com.fixflow.dto.MaintenancePlanDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.BizNoService;
import com.fixflow.service.ContractService;
import com.fixflow.service.NotificationService;
import com.fixflow.service.WorkOrderService;
import com.fixflow.vo.WarrantyCheckVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ContractServiceImpl implements ContractService {
    private final CtrContractMapper contractMapper;
    private final CtrContractDeviceMapper contractDeviceMapper;
    private final CtrMaintenancePlanMapper planMapper;
    private final CusCustomerMapper customerMapper;
    private final AstDeviceMapper deviceMapper;
    private final WkoOrderMapper orderMapper;
    private final BizNoService bizNoService;
    private final WorkOrderService workOrderService;
    private final NotificationService notificationService;

    @Override
    public PageResult<Map<String, Object>> page(long current, long size, String keyword, String status, Long customerId) {
        LambdaQueryWrapper<CtrContract> wrapper = new LambdaQueryWrapper<CtrContract>().orderByDesc(CtrContract::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(CtrContract::getName, keyword).or().like(CtrContract::getContractNo, keyword));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(CtrContract::getStatus, status);
        }
        if (customerId != null) {
            wrapper.eq(CtrContract::getCustomerId, customerId);
        }
        Page<CtrContract> page = contractMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (CtrContract c : page.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("contractNo", c.getContractNo());
            m.put("name", c.getName());
            m.put("customerId", c.getCustomerId());
            CusCustomer customer = customerMapper.selectById(c.getCustomerId());
            m.put("customerName", customer == null ? null : customer.getName());
            m.put("type", c.getType());
            m.put("amount", c.getAmount());
            m.put("startDate", c.getStartDate());
            m.put("endDate", c.getEndDate());
            m.put("serviceCycle", c.getServiceCycle());
            m.put("serviceTimes", c.getServiceTimes());
            m.put("status", c.getStatus());
            m.put("expiringSoon", "ACTIVE".equals(c.getStatus()) && c.getEndDate() != null
                    && !c.getEndDate().isBefore(LocalDate.now()) && !c.getEndDate().isAfter(LocalDate.now().plusDays(30)));
            m.put("createdAt", c.getCreatedAt());
            records.add(m);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Map<String, Object> detail(Long id) {
        CtrContract contract = contractMapper.selectById(id);
        if (contract == null) {
            throw BizException.notFound("合同不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("contract", contract);
        result.put("customer", customerMapper.selectById(contract.getCustomerId()));
        List<Map<String, Object>> devices = new ArrayList<>();
        List<CtrContractDevice> links = contractDeviceMapper.selectList(new LambdaQueryWrapper<CtrContractDevice>()
                .eq(CtrContractDevice::getContractId, id));
        for (CtrContractDevice link : links) {
            AstDevice d = deviceMapper.selectById(link.getDeviceId());
            if (d != null) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", d.getId());
                m.put("deviceNo", d.getDeviceNo());
                m.put("name", d.getName());
                m.put("brand", d.getBrand());
                m.put("model", d.getModel());
                m.put("sn", d.getSn());
                devices.add(m);
            }
        }
        result.put("devices", devices);
        result.put("plans", planMapper.selectList(new LambdaQueryWrapper<CtrMaintenancePlan>()
                .eq(CtrMaintenancePlan::getContractId, id).orderByAsc(CtrMaintenancePlan::getPlanDate)));
        return result;
    }

    @Override
    @Transactional
    public Long create(ContractDTO dto) {
        if (customerMapper.selectById(dto.customerId()) == null) {
            throw new BizException(400, "合同客户不存在");
        }
        if (dto.endDate().isBefore(dto.startDate())) {
            throw new BizException(400, "合同到期日期不能早于生效日期");
        }
        CtrContract c = new CtrContract();
        c.setContractNo(bizNoService.next("CT", 4));
        c.setCustomerId(dto.customerId());
        c.setName(dto.name().trim());
        c.setType(dto.type() == null || dto.type().isBlank() ? "ANNUAL" : dto.type());
        c.setAmount(dto.amount() == null ? java.math.BigDecimal.ZERO : dto.amount());
        c.setStartDate(dto.startDate());
        c.setEndDate(dto.endDate());
        c.setServiceScope(dto.serviceScope());
        c.setServiceTimes(dto.serviceTimes() == null ? 0 : dto.serviceTimes());
        c.setServiceCycle(dto.serviceCycle() == null || dto.serviceCycle().isBlank() ? "NONE" : dto.serviceCycle());
        if (!List.of("NONE", "MONTH", "QUARTER", "YEAR").contains(c.getServiceCycle())) {
            throw new BizException(400, "无效的服务周期");
        }
        c.setWarrantyPolicy(dto.warrantyPolicy());
        c.setAttachmentUrl(dto.attachmentUrl());
        c.setStatus("DRAFT");
        c.setRemark(dto.remark());
        c.setCreatedBy(SecurityUtils.userId());
        contractMapper.insert(c);
        bindDevices(c.getId(), dto.customerId(), dto.deviceIds());
        return c.getId();
    }

    private void bindDevices(Long contractId, Long customerId, List<Long> deviceIds) {
        contractDeviceMapper.delete(new LambdaQueryWrapper<CtrContractDevice>().eq(CtrContractDevice::getContractId, contractId));
        if (deviceIds == null) {
            return;
        }
        for (Long deviceId : new LinkedHashSet<>(deviceIds)) {
            AstDevice device = deviceMapper.selectById(deviceId);
            if (device == null) {
                throw new BizException(400, "设备不存在: " + deviceId);
            }
            if (!device.getCustomerId().equals(customerId)) {
                throw new BizException(400, "设备【" + device.getName() + "】不属于该合同客户");
            }
            CtrContractDevice link = new CtrContractDevice();
            link.setContractId(contractId);
            link.setDeviceId(deviceId);
            contractDeviceMapper.insert(link);
        }
    }

    @Override
    @Transactional
    public void update(Long id, ContractDTO dto) {
        CtrContract c = contractMapper.selectById(id);
        if (c == null) {
            throw BizException.notFound("合同不存在");
        }
        if (!"DRAFT".equals(c.getStatus())) {
            throw new BizException(400, "仅草稿状态的合同可以编辑");
        }
        if (dto.endDate().isBefore(dto.startDate())) {
            throw new BizException(400, "合同到期日期不能早于生效日期");
        }
        if (customerMapper.selectById(dto.customerId()) == null) {
            throw new BizException(400, "合同客户不存在");
        }
        c.setCustomerId(dto.customerId());
        c.setName(dto.name().trim());
        if (dto.type() != null && !dto.type().isBlank()) {
            c.setType(dto.type());
        }
        c.setAmount(dto.amount() == null ? java.math.BigDecimal.ZERO : dto.amount());
        c.setStartDate(dto.startDate());
        c.setEndDate(dto.endDate());
        c.setServiceScope(dto.serviceScope());
        c.setServiceTimes(dto.serviceTimes() == null ? 0 : dto.serviceTimes());
        if (dto.serviceCycle() != null && !dto.serviceCycle().isBlank()) {
            if (!List.of("NONE", "MONTH", "QUARTER", "YEAR").contains(dto.serviceCycle())) {
                throw new BizException(400, "无效的服务周期");
            }
            c.setServiceCycle(dto.serviceCycle());
        }
        c.setWarrantyPolicy(dto.warrantyPolicy());
        c.setAttachmentUrl(dto.attachmentUrl());
        c.setRemark(dto.remark());
        contractMapper.updateById(c);
        bindDevices(id, dto.customerId(), dto.deviceIds());
    }

    @Override
    @Transactional
    public void activate(Long id) {
        CtrContract c = contractMapper.selectById(id);
        if (c == null) {
            throw BizException.notFound("合同不存在");
        }
        if (!"DRAFT".equals(c.getStatus())) {
            throw new BizException(400, "仅草稿状态的合同可以生效");
        }
        OffsetDateTime now = OffsetDateTime.now();
        contractMapper.update(null, new LambdaUpdateWrapper<CtrContract>()
                .eq(CtrContract::getId, id).eq(CtrContract::getStatus, "DRAFT")
                .set(CtrContract::getStatus, "ACTIVE").set(CtrContract::getSignedAt, now)
                .set(CtrContract::getUpdatedAt, now));
        // 自动生成定期保养计划
        int months = switch (c.getServiceCycle() == null ? "NONE" : c.getServiceCycle()) {
            case "MONTH" -> 1;
            case "QUARTER" -> 3;
            case "YEAR" -> 12;
            default -> 0;
        };
        if (months > 0 && c.getServiceTimes() != null && c.getServiceTimes() > 0) {
            for (int i = 0; i < c.getServiceTimes(); i++) {
                LocalDate planDate = c.getStartDate().plusMonths((long) i * months);
                if (planDate.isAfter(c.getEndDate())) {
                    break;
                }
                CtrMaintenancePlan plan = new CtrMaintenancePlan();
                plan.setContractId(c.getId());
                plan.setCustomerId(c.getCustomerId());
                plan.setTitle(c.getName() + " 第 " + (i + 1) + " 次定期保养");
                plan.setPlanDate(planDate);
                plan.setCycle(c.getServiceCycle());
                plan.setStatus("PENDING");
                plan.setRemark("合同生效自动生成");
                planMapper.insert(plan);
            }
        }
    }

    @Override
    @Transactional
    public void terminate(Long id, String reason) {
        CtrContract c = contractMapper.selectById(id);
        if (c == null) {
            throw BizException.notFound("合同不存在");
        }
        if (!List.of("DRAFT", "ACTIVE").contains(c.getStatus())) {
            throw new BizException(400, "当前合同状态不允许终止");
        }
        c.setStatus("TERMINATED");
        c.setRemark((c.getRemark() == null ? "" : c.getRemark()) + "（终止原因：" + (reason == null ? "未说明" : reason) + "）");
        contractMapper.updateById(c);
        planMapper.update(null, new LambdaUpdateWrapper<CtrMaintenancePlan>()
                .eq(CtrMaintenancePlan::getContractId, id).eq(CtrMaintenancePlan::getStatus, "PENDING")
                .set(CtrMaintenancePlan::getStatus, "CANCELLED"));
    }

    @Override
    public void delete(Long id) {
        CtrContract c = contractMapper.selectById(id);
        if (c == null) {
            throw BizException.notFound("合同不存在");
        }
        if (!"DRAFT".equals(c.getStatus())) {
            throw new BizException(400, "仅草稿状态的合同可以删除");
        }
        contractDeviceMapper.delete(new LambdaQueryWrapper<CtrContractDevice>().eq(CtrContractDevice::getContractId, id));
        planMapper.delete(new LambdaQueryWrapper<CtrMaintenancePlan>().eq(CtrMaintenancePlan::getContractId, id));
        contractMapper.deleteById(id);
    }

    @Override
    public List<CtrMaintenancePlan> plans(Long contractId, String status) {
        LambdaQueryWrapper<CtrMaintenancePlan> wrapper = new LambdaQueryWrapper<CtrMaintenancePlan>()
                .orderByAsc(CtrMaintenancePlan::getPlanDate);
        if (contractId != null) {
            wrapper.eq(CtrMaintenancePlan::getContractId, contractId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(CtrMaintenancePlan::getStatus, status);
        }
        return planMapper.selectList(wrapper);
    }

    @Override
    public Long createPlan(MaintenancePlanDTO dto) {
        CtrContract contract = contractMapper.selectById(dto.contractId());
        if (contract == null) {
            throw new BizException(400, "合同不存在");
        }
        if (dto.deviceId() != null && deviceMapper.selectById(dto.deviceId()) == null) {
            throw new BizException(400, "设备不存在");
        }
        CtrMaintenancePlan plan = new CtrMaintenancePlan();
        plan.setContractId(contract.getId());
        plan.setCustomerId(contract.getCustomerId());
        plan.setDeviceId(dto.deviceId());
        plan.setTitle(dto.title());
        plan.setPlanDate(dto.planDate());
        plan.setCycle(dto.cycle() == null ? "NONE" : dto.cycle());
        plan.setStatus("PENDING");
        plan.setRemark(dto.remark());
        planMapper.insert(plan);
        return plan.getId();
    }

    @Override
    public void completePlan(Long id) {
        CtrMaintenancePlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw BizException.notFound("保养计划不存在");
        }
        plan.setStatus("DONE");
        planMapper.updateById(plan);
    }

    @Override
    public void cancelPlan(Long id) {
        CtrMaintenancePlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw BizException.notFound("保养计划不存在");
        }
        if ("DONE".equals(plan.getStatus())) {
            throw new BizException(400, "已完成的保养计划不能取消");
        }
        plan.setStatus("CANCELLED");
        planMapper.updateById(plan);
    }

    @Override
    @Transactional
    public Long generateOrderForPlan(Long planId) {
        CtrMaintenancePlan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw BizException.notFound("保养计划不存在");
        }
        if (!"PENDING".equals(plan.getStatus())) {
            throw new BizException(400, "仅待执行的保养计划可以生成工单");
        }
        CtrContract contract = contractMapper.selectById(plan.getContractId());
        if (contract == null || !"ACTIVE".equals(contract.getStatus())) {
            throw new BizException(400, "订单所属合同未生效");
        }
        Long orderId = workOrderService.createMaintenanceOrder(plan.getCustomerId(), plan.getDeviceId(),
                plan.getTitle(), "合同 " + contract.getContractNo() + " 定期保养");
        plan.setOrderId(orderId);
        plan.setStatus("DONE");
        planMapper.updateById(plan);
        return orderId;
    }

    @Override
    public WarrantyCheckVO warrantyCheck(Long deviceId, LocalDate date) {
        LocalDate checkDate = date == null ? LocalDate.now() : date;
        AstDevice device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw BizException.notFound("设备不存在");
        }
        WarrantyCheckVO vo = new WarrantyCheckVO();
        vo.setDeviceWarrantyEndDate(device.getWarrantyEnd());
        // 1. 检查有效合同
        List<CtrContractDevice> links = contractDeviceMapper.selectList(new LambdaQueryWrapper<CtrContractDevice>()
                .eq(CtrContractDevice::getDeviceId, deviceId));
        for (CtrContractDevice link : links) {
            CtrContract contract = contractMapper.selectById(link.getContractId());
            if (contract != null && "ACTIVE".equals(contract.getStatus())
                    && !checkDate.isBefore(contract.getStartDate()) && !checkDate.isAfter(contract.getEndDate())) {
                vo.setCovered(true);
                vo.setSource("CONTRACT");
                vo.setContractNo(contract.getContractNo());
                vo.setContractEndDate(contract.getEndDate());
                vo.setReason("设备在有效服务合同 " + contract.getContractNo() + " 保障范围内（" + contract.getStartDate()
                        + " 至 " + contract.getEndDate() + "），可享受合同约定服务");
                return vo;
            }
        }
        // 2. 检查设备自身保修期
        if (device.getWarrantyStart() != null && device.getWarrantyEnd() != null
                && !checkDate.isBefore(device.getWarrantyStart()) && !checkDate.isAfter(device.getWarrantyEnd())) {
            vo.setCovered(true);
            vo.setSource("DEVICE_WARRANTY");
            vo.setReason("设备处于厂家保修期内（至 " + device.getWarrantyEnd() + "），可保修期内免费维修");
            return vo;
        }
        vo.setCovered(false);
        vo.setSource("NONE");
        vo.setReason("该设备在 " + checkDate + " 不在任何有效合同或保修期内，属于保修期外收费维修");
        return vo;
    }

    @Override
    public int expireContracts() {
        int count = 0;
        LocalDate today = LocalDate.now();
        List<CtrContract> expired = contractMapper.selectList(new LambdaQueryWrapper<CtrContract>()
                .eq(CtrContract::getStatus, "ACTIVE").lt(CtrContract::getEndDate, today));
        for (CtrContract c : expired) {
            c.setStatus("EXPIRED");
            contractMapper.updateById(c);
            count++;
        }
        return count;
    }

    @Override
    public List<CtrContract> expiringContracts(int days) {
        LocalDate today = LocalDate.now();
        return contractMapper.selectList(new LambdaQueryWrapper<CtrContract>()
                .eq(CtrContract::getStatus, "ACTIVE")
                .ge(CtrContract::getEndDate, today)
                .le(CtrContract::getEndDate, today.plusDays(days)));
    }

    @Override
    @Transactional
    public int generateDuePlanOrders() {
        int count = 0;
        List<CtrMaintenancePlan> due = planMapper.selectList(new LambdaQueryWrapper<CtrMaintenancePlan>()
                .eq(CtrMaintenancePlan::getStatus, "PENDING").le(CtrMaintenancePlan::getPlanDate, LocalDate.now()));
        for (CtrMaintenancePlan plan : due) {
            CtrContract contract = contractMapper.selectById(plan.getContractId());
            if (contract == null || !"ACTIVE".equals(contract.getStatus())) {
                continue;
            }
            Long orderId = workOrderService.createMaintenanceOrder(plan.getCustomerId(), plan.getDeviceId(),
                    plan.getTitle(), "合同 " + contract.getContractNo() + " 定期保养（系统自动生成）");
            plan.setOrderId(orderId);
            plan.setStatus("DONE");
            planMapper.updateById(plan);
            count++;
        }
        return count;
    }
}
