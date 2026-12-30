package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.dto.CustomerDTO;
import com.fixflow.dto.FollowDTO;
import com.fixflow.dto.MergeDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.BizNoService;
import com.fixflow.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private final CusCustomerMapper customerMapper;
    private final CusFollowRecordMapper followMapper;
    private final AstDeviceMapper deviceMapper;
    private final WkoOrderMapper orderMapper;
    private final CtrContractMapper contractMapper;
    private final AftComplaintMapper complaintMapper;
    private final AftFollowUpMapper followUpMapper;
    private final AftReviewMapper reviewMapper;
    private final BizNoService bizNoService;

    @Override
    public PageResult<CusCustomer> page(long current, long size, String keyword, String type, String level) {
        LambdaQueryWrapper<CusCustomer> wrapper = buildWrapper(keyword, type, level)
                .orderByDesc(CusCustomer::getCreatedAt);
        Page<CusCustomer> page = customerMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    private LambdaQueryWrapper<CusCustomer> buildWrapper(String keyword, String type, String level) {
        LambdaQueryWrapper<CusCustomer> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(CusCustomer::getName, keyword).or().like(CusCustomer::getPhone, keyword)
                    .or().like(CusCustomer::getContactName, keyword).or().like(CusCustomer::getCustomerNo, keyword));
        }
        if (type != null && !type.isBlank()) {
            wrapper.eq(CusCustomer::getType, type);
        }
        if (level != null && !level.isBlank()) {
            wrapper.eq(CusCustomer::getLevel, level);
        }
        return wrapper;
    }

    @Override
    public Map<String, Object> detail(Long id) {
        CusCustomer customer = customerMapper.selectById(id);
        if (customer == null) {
            throw BizException.notFound("客户不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("customer", customer);
        result.put("devices", deviceMapper.selectList(new LambdaQueryWrapper<AstDevice>()
                .eq(AstDevice::getCustomerId, id).orderByDesc(AstDevice::getCreatedAt)));
        result.put("follows", followMapper.selectList(new LambdaQueryWrapper<CusFollowRecord>()
                .eq(CusFollowRecord::getCustomerId, id).orderByDesc(CusFollowRecord::getCreatedAt)));
        result.put("orders", orderMapper.selectList(new LambdaQueryWrapper<WkoOrder>()
                .eq(WkoOrder::getCustomerId, id).orderByDesc(WkoOrder::getCreatedAt).last("limit 20")));
        result.put("contracts", contractMapper.selectList(new LambdaQueryWrapper<CtrContract>()
                .eq(CtrContract::getCustomerId, id).orderByDesc(CtrContract::getCreatedAt)));
        return result;
    }

    @Override
    public Long create(CustomerDTO dto) {
        if (dto.phone() != null && !dto.phone().isBlank()) {
            Long dup = customerMapper.selectCount(new LambdaQueryWrapper<CusCustomer>().eq(CusCustomer::getPhone, dto.phone().trim()));
            if (dup != null && dup > 0) {
                throw BizException.conflict("该手机号已存在客户档案，请先查重或执行客户合并");
            }
        }
        CusCustomer customer = new CusCustomer();
        customer.setCustomerNo(bizNoService.next("CUS", 4));
        customer.setName(dto.name().trim());
        customer.setType(dto.type() == null || dto.type().isBlank() ? "PERSONAL" : dto.type());
        customer.setContactName(dto.contactName());
        customer.setPhone(dto.phone());
        customer.setPhoneAlt(dto.phoneAlt());
        customer.setAddress(dto.address());
        customer.setTags(dto.tags());
        customer.setLevel(dto.level() == null || dto.level().isBlank() ? "NORMAL" : dto.level());
        customer.setSource(dto.source());
        customer.setRemark(dto.remark());
        customer.setCreatedBy(SecurityUtils.userId());
        customerMapper.insert(customer);
        return customer.getId();
    }

    @Override
    public void update(Long id, CustomerDTO dto) {
        CusCustomer customer = customerMapper.selectById(id);
        if (customer == null) {
            throw BizException.notFound("客户不存在");
        }
        if (dto.phone() != null && !dto.phone().isBlank() && !dto.phone().equals(customer.getPhone())) {
            Long dup = customerMapper.selectCount(new LambdaQueryWrapper<CusCustomer>()
                    .eq(CusCustomer::getPhone, dto.phone().trim()).ne(CusCustomer::getId, id));
            if (dup != null && dup > 0) {
                throw BizException.conflict("该手机号已被其他客户使用");
            }
        }
        customer.setName(dto.name().trim());
        if (dto.type() != null) {
            customer.setType(dto.type());
        }
        customer.setContactName(dto.contactName());
        customer.setPhone(dto.phone());
        customer.setPhoneAlt(dto.phoneAlt());
        customer.setAddress(dto.address());
        customer.setTags(dto.tags());
        if (dto.level() != null) {
            customer.setLevel(dto.level());
        }
        customer.setSource(dto.source());
        customer.setRemark(dto.remark());
        customerMapper.updateById(customer);
    }

    @Override
    public void delete(Long id) {
        if (customerMapper.deleteById(id) == 0) {
            throw BizException.notFound("客户不存在");
        }
    }

    @Override
    public List<CusCustomer> duplicates(String phone, String name) {
        LambdaQueryWrapper<CusCustomer> wrapper = new LambdaQueryWrapper<>();
        if (phone != null && !phone.isBlank()) {
            wrapper.eq(CusCustomer::getPhone, phone.trim());
        } else if (name != null && !name.isBlank()) {
            wrapper.like(CusCustomer::getName, name.trim());
        } else {
            throw new BizException(400, "请提供手机号或客户名称");
        }
        return customerMapper.selectList(wrapper.orderByDesc(CusCustomer::getCreatedAt).last("limit 20"));
    }

    @Override
    public List<CusFollowRecord> follows(Long customerId) {
        return followMapper.selectList(new LambdaQueryWrapper<CusFollowRecord>()
                .eq(CusFollowRecord::getCustomerId, customerId).orderByDesc(CusFollowRecord::getCreatedAt));
    }

    @Override
    public Long addFollow(Long customerId, FollowDTO dto) {
        if (customerMapper.selectById(customerId) == null) {
            throw BizException.notFound("客户不存在");
        }
        CusFollowRecord record = new CusFollowRecord();
        record.setCustomerId(customerId);
        record.setContent(dto.content());
        record.setNextFollowAt(dto.nextFollowAt());
        record.setCreatedBy(SecurityUtils.userId());
        record.setCreatedByName(SecurityUtils.current().getNickname());
        followMapper.insert(record);
        return record.getId();
    }

    @Override
    @Transactional
    public void merge(MergeDTO dto) {
        if (dto.sourceId().equals(dto.targetId())) {
            throw new BizException(400, "源客户与目标客户不能相同");
        }
        CusCustomer source = customerMapper.selectById(dto.sourceId());
        CusCustomer target = customerMapper.selectById(dto.targetId());
        if (source == null || target == null) {
            throw BizException.notFound("客户不存在");
        }
        deviceMapper.update(null, new LambdaUpdateWrapper<AstDevice>()
                .eq(AstDevice::getCustomerId, dto.sourceId()).set(AstDevice::getCustomerId, dto.targetId()));
        orderMapper.update(null, new LambdaUpdateWrapper<WkoOrder>()
                .eq(WkoOrder::getCustomerId, dto.sourceId()).set(WkoOrder::getCustomerId, dto.targetId()));
        contractMapper.update(null, new LambdaUpdateWrapper<CtrContract>()
                .eq(CtrContract::getCustomerId, dto.sourceId()).set(CtrContract::getCustomerId, dto.targetId()));
        followMapper.update(null, new LambdaUpdateWrapper<CusFollowRecord>()
                .eq(CusFollowRecord::getCustomerId, dto.sourceId()).set(CusFollowRecord::getCustomerId, dto.targetId()));
        complaintMapper.update(null, new LambdaUpdateWrapper<AftComplaint>()
                .eq(AftComplaint::getCustomerId, dto.sourceId()).set(AftComplaint::getCustomerId, dto.targetId()));
        followUpMapper.update(null, new LambdaUpdateWrapper<AftFollowUp>()
                .eq(AftFollowUp::getCustomerId, dto.sourceId()).set(AftFollowUp::getCustomerId, dto.targetId()));
        reviewMapper.update(null, new LambdaUpdateWrapper<AftReview>()
                .eq(AftReview::getCustomerId, dto.sourceId()).set(AftReview::getCustomerId, dto.targetId()));
        customerMapper.deleteById(dto.sourceId());
    }

    @Override
    public Map<String, Object> importCsv(InputStream inputStream) {
        int success = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                if (lineNo == 1 && (line.contains("客户名称") || line.toLowerCase().startsWith("name"))) {
                    continue;
                }
                String[] cols = line.split(",", -1);
                if (cols.length < 2 || cols[0].trim().isEmpty()) {
                    skipped++;
                    errors.add("第 " + lineNo + " 行格式不正确");
                    continue;
                }
                String name = cols[0].trim();
                String phone = cols.length > 3 ? cols[3].trim() : "";
                if (!phone.isEmpty()) {
                    Long dup = customerMapper.selectCount(new LambdaQueryWrapper<CusCustomer>().eq(CusCustomer::getPhone, phone));
                    if (dup != null && dup > 0) {
                        skipped++;
                        errors.add("第 " + lineNo + " 行手机号已存在，已跳过");
                        continue;
                    }
                }
                try {
                    CusCustomer c = new CusCustomer();
                    c.setCustomerNo(bizNoService.next("CUS", 4));
                    c.setName(name);
                    c.setType(col(cols, 1, "PERSONAL"));
                    c.setContactName(col(cols, 2, null));
                    c.setPhone(phone.isEmpty() ? null : phone);
                    c.setAddress(col(cols, 4, null));
                    c.setLevel(col(cols, 5, "NORMAL"));
                    c.setSource(col(cols, 6, "导入"));
                    c.setTags(col(cols, 7, null));
                    c.setCreatedBy(SecurityUtils.currentOrNull() == null ? null : SecurityUtils.userId());
                    customerMapper.insert(c);
                    success++;
                } catch (Exception e) {
                    skipped++;
                    errors.add("第 " + lineNo + " 行导入失败: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            throw new BizException(400, "CSV 解析失败: " + e.getMessage());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("skipped", skipped);
        result.put("errors", errors);
        return result;
    }

    private String col(String[] cols, int idx, String def) {
        if (idx >= cols.length) {
            return def;
        }
        String v = cols[idx].trim();
        return v.isEmpty() ? def : v;
    }

    @Override
    public String exportCsv(String keyword) {
        List<CusCustomer> list = customerMapper.selectList(buildWrapper(keyword, null, null).orderByAsc(CusCustomer::getId));
        StringBuilder sb = new StringBuilder();
        sb.append("客户编号,客户名称,客户类型,联系人,手机号码,备用电话,地址,等级,来源,标签,备注\n");
        for (CusCustomer c : list) {
            sb.append(csv(c.getCustomerNo())).append(',').append(csv(c.getName())).append(',')
                    .append(csv(c.getType())).append(',').append(csv(c.getContactName())).append(',')
                    .append(csv(c.getPhone())).append(',').append(csv(c.getPhoneAlt())).append(',')
                    .append(csv(c.getAddress())).append(',').append(csv(c.getLevel())).append(',')
                    .append(csv(c.getSource())).append(',').append(csv(c.getTags())).append(',')
                    .append(csv(c.getRemark())).append('\n');
        }
        return sb.toString();
    }

    private String csv(String v) {
        if (v == null) {
            return "";
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    @Override
    public List<Map<String, Object>> options() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (CusCustomer c : customerMapper.selectList(new LambdaQueryWrapper<CusCustomer>()
                .select(CusCustomer::getId, CusCustomer::getName, CusCustomer::getPhone, CusCustomer::getAddress)
                .orderByDesc(CusCustomer::getId).last("limit 300"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("phone", c.getPhone());
            m.put("address", c.getAddress());
            list.add(m);
        }
        return list;
    }
}
