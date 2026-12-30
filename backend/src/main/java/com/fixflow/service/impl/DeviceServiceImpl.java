package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.dto.DeviceCategoryDTO;
import com.fixflow.dto.DeviceDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.BizNoService;
import com.fixflow.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class DeviceServiceImpl implements DeviceService {
    private final AstDeviceMapper deviceMapper;
    private final AstDeviceCategoryMapper categoryMapper;
    private final AstDeviceHistoryMapper historyMapper;
    private final CusCustomerMapper customerMapper;
    private final WkoOrderMapper orderMapper;
    private final BizNoService bizNoService;

    @Override
    public PageResult<Map<String, Object>> page(long current, long size, String keyword, Long customerId, Long categoryId, String status) {
        LambdaQueryWrapper<AstDevice> wrapper = new LambdaQueryWrapper<AstDevice>().orderByDesc(AstDevice::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(AstDevice::getName, keyword).or().like(AstDevice::getDeviceNo, keyword)
                    .or().like(AstDevice::getSn, keyword).or().like(AstDevice::getBrand, keyword)
                    .or().like(AstDevice::getModel, keyword));
        }
        if (customerId != null) {
            wrapper.eq(AstDevice::getCustomerId, customerId);
        }
        if (categoryId != null) {
            wrapper.eq(AstDevice::getCategoryId, categoryId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(AstDevice::getStatus, status);
        }
        Page<AstDevice> page = deviceMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        Map<Long, String> categoryNames = new HashMap<>();
        for (AstDeviceCategory c : categoryMapper.selectList(null)) {
            categoryNames.put(c.getId(), c.getName());
        }
        Map<Long, String> customerNames = new HashMap<>();
        for (CusCustomer c : customerMapper.selectList(null)) {
            customerNames.put(c.getId(), c.getName());
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (AstDevice d : page.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("deviceNo", d.getDeviceNo());
            m.put("name", d.getName());
            m.put("customerId", d.getCustomerId());
            m.put("customerName", customerNames.get(d.getCustomerId()));
            m.put("categoryId", d.getCategoryId());
            m.put("categoryName", categoryNames.get(d.getCategoryId()));
            m.put("brand", d.getBrand());
            m.put("model", d.getModel());
            m.put("sn", d.getSn());
            m.put("location", d.getLocation());
            m.put("warrantyStart", d.getWarrantyStart());
            m.put("warrantyEnd", d.getWarrantyEnd());
            m.put("status", d.getStatus());
            m.put("createdAt", d.getCreatedAt());
            records.add(m);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Map<String, Object> detail(Long id) {
        AstDevice device = deviceMapper.selectById(id);
        if (device == null) {
            throw BizException.notFound("设备不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("device", device);
        result.put("customer", customerMapper.selectById(device.getCustomerId()));
        result.put("category", device.getCategoryId() == null ? null : categoryMapper.selectById(device.getCategoryId()));
        List<Map<String, Object>> histories = new ArrayList<>();
        for (AstDeviceHistory h : historyMapper.selectList(new LambdaQueryWrapper<AstDeviceHistory>()
                .eq(AstDeviceHistory::getDeviceId, id).orderByDesc(AstDeviceHistory::getOccurredAt))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId());
            m.put("type", h.getType());
            m.put("summary", h.getSummary());
            m.put("orderId", h.getOrderId());
            m.put("technicianId", h.getTechnicianId());
            m.put("occurredAt", h.getOccurredAt());
            histories.add(m);
        }
        result.put("histories", histories);
        result.put("orders", orderMapper.selectList(new LambdaQueryWrapper<WkoOrder>()
                .eq(WkoOrder::getDeviceId, id).orderByDesc(WkoOrder::getCreatedAt).last("limit 20")));
        return result;
    }

    @Override
    public Long create(DeviceDTO dto) {
        validateCustomer(dto.customerId());
        if (dto.warrantyStart() != null && dto.warrantyEnd() != null && dto.warrantyEnd().isBefore(dto.warrantyStart())) {
            throw new BizException(400, "保修结束日期不能早于开始日期");
        }
        AstDevice device = new AstDevice();
        device.setCustomerId(dto.customerId());
        device.setDeviceNo(bizNoService.next("DEV", 4));
        device.setName(dto.name());
        device.setCategoryId(dto.categoryId());
        device.setBrand(dto.brand());
        device.setModel(dto.model());
        device.setSn(dto.sn());
        device.setLocation(dto.location());
        device.setPurchaseDate(dto.purchaseDate());
        device.setInstallDate(dto.installDate());
        device.setWarrantyStart(dto.warrantyStart());
        device.setWarrantyEnd(dto.warrantyEnd());
        device.setStatus(dto.status() == null || dto.status().isBlank() ? "NORMAL" : dto.status());
        device.setPhotoUrl(dto.photoUrl());
        device.setRemark(dto.remark());
        device.setCreatedBy(SecurityUtils.currentOrNull() == null ? null : SecurityUtils.userId());
        deviceMapper.insert(device);
        return device.getId();
    }

    private void validateCustomer(Long customerId) {
        if (customerMapper.selectById(customerId) == null) {
            throw new BizException(400, "所属客户不存在");
        }
    }

    @Override
    public void update(Long id, DeviceDTO dto) {
        AstDevice device = deviceMapper.selectById(id);
        if (device == null) {
            throw BizException.notFound("设备不存在");
        }
        validateCustomer(dto.customerId());
        if (dto.warrantyStart() != null && dto.warrantyEnd() != null && dto.warrantyEnd().isBefore(dto.warrantyStart())) {
            throw new BizException(400, "保修结束日期不能早于开始日期");
        }
        device.setCustomerId(dto.customerId());
        device.setName(dto.name());
        device.setCategoryId(dto.categoryId());
        device.setBrand(dto.brand());
        device.setModel(dto.model());
        device.setSn(dto.sn());
        device.setLocation(dto.location());
        device.setPurchaseDate(dto.purchaseDate());
        device.setInstallDate(dto.installDate());
        device.setWarrantyStart(dto.warrantyStart());
        device.setWarrantyEnd(dto.warrantyEnd());
        if (dto.status() != null && !dto.status().isBlank()) {
            device.setStatus(dto.status());
        }
        device.setPhotoUrl(dto.photoUrl());
        device.setRemark(dto.remark());
        deviceMapper.updateById(device);
    }

    @Override
    public void delete(Long id) {
        if (deviceMapper.deleteById(id) == 0) {
            throw BizException.notFound("设备不存在");
        }
    }

    @Override
    public List<AstDeviceCategory> categories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<AstDeviceCategory>()
                .orderByAsc(AstDeviceCategory::getSort, AstDeviceCategory::getId));
    }

    @Override
    public Long createCategory(DeviceCategoryDTO dto) {
        AstDeviceCategory category = new AstDeviceCategory();
        category.setParentId(dto.parentId() == null ? 0L : dto.parentId());
        category.setName(dto.name());
        category.setCode(dto.code());
        category.setSort(dto.sort() == null ? 0 : dto.sort());
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    public void updateCategory(Long id, DeviceCategoryDTO dto) {
        AstDeviceCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw BizException.notFound("设备分类不存在");
        }
        category.setName(dto.name());
        category.setCode(dto.code());
        if (dto.sort() != null) {
            category.setSort(dto.sort());
        }
        categoryMapper.updateById(category);
    }

    @Override
    public void deleteCategory(Long id) {
        Long used = deviceMapper.selectCount(new LambdaQueryWrapper<AstDevice>().eq(AstDevice::getCategoryId, id));
        if (used != null && used > 0) {
            throw new BizException(400, "该分类下存在设备，无法删除");
        }
        if (categoryMapper.deleteById(id) == 0) {
            throw BizException.notFound("设备分类不存在");
        }
    }
}
