package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.TenantUpdateDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.FeatureService;
import com.fixflow.service.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {
    private final TntTenantMapper tenantMapper;
    private final TntPlanMapper planMapper;
    private final SysUserMapper userMapper;
    private final CusCustomerMapper customerMapper;
    private final AstDeviceMapper deviceMapper;
    private final WkoOrderMapper orderMapper;
    private final FinQuoteMapper quoteMapper;
    private final FinPaymentMapper paymentMapper;
    private final FeatureService featureService;

    @Override
    public Map<String, Object> current() {
        Long tenantId = SecurityUtils.tenantId();
        TntTenant tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            throw BizException.notFound("企业信息不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", tenant);
        TntPlan plan = tenant.getPlanId() == null ? null : planMapper.selectById(tenant.getPlanId());
        result.put("plan", plan);
        result.put("features", featureService.currentFeatures());
        long userCount = userMapper.selectCount(null);
        result.put("userCount", userCount);
        result.put("userLimit", tenant.getUserLimit());
        long orderCount = orderMapper.selectCount(null);
        result.put("orderCount", orderCount);
        long customerCount = customerMapper.selectCount(null);
        result.put("customerCount", customerCount);
        if (tenant.getPlanExpiresAt() != null) {
            long days = ChronoUnit.DAYS.between(OffsetDateTime.now(), tenant.getPlanExpiresAt());
            result.put("daysLeft", days);
        }
        return result;
    }

    @Override
    public void updateSelf(TenantUpdateDTO dto) {
        TntTenant tenant = tenantMapper.selectById(SecurityUtils.tenantId());
        if (tenant == null) {
            throw BizException.notFound("企业信息不存在");
        }
        tenant.setName(dto.name().trim());
        tenant.setLogo(dto.logo());
        tenant.setContactName(dto.contactName());
        tenant.setContactPhone(dto.contactPhone());
        tenant.setAddress(dto.address());
        tenant.setRemark(dto.remark());
        tenantMapper.updateById(tenant);
    }

    @Override
    public void exportData(OutputStream outputStream) throws IOException {
        TntTenant tenant = tenantMapper.selectById(SecurityUtils.tenantId());
        String code = tenant == null ? "tenant" : tenant.getCode();
        ZipOutputStream zip = new ZipOutputStream(outputStream, StandardCharsets.UTF_8);
        writeEntry(zip, "customers.csv", customersCsv());
        writeEntry(zip, "devices.csv", devicesCsv());
        writeEntry(zip, "work_orders.csv", ordersCsv());
        writeEntry(zip, "quotes.csv", quotesCsv());
        writeEntry(zip, "payments.csv", paymentsCsv());
        writeEntry(zip, "README.txt", "FixFlow 租户数据导出\n企业编码：" + code + "\n导出时间：" + OffsetDateTime.now()
                + "\n说明：本压缩包包含该租户的核心业务数据（客户、设备、工单、报价、收款），数据仅限本租户可见。\n");
        zip.finish();
    }

    private void writeEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        Writer writer = new OutputStreamWriter(zip, StandardCharsets.UTF_8);
        writer.write('\uFEFF');
        writer.write(content);
        writer.flush();
        zip.closeEntry();
    }

    private String esc(Object v) {
        if (v == null) {
            return "";
        }
        String s = String.valueOf(v);
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private String line(Object... cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(esc(cols[i]));
        }
        return sb.append('\n').toString();
    }

    private String customersCsv() {
        StringBuilder sb = new StringBuilder("客户编号,客户名称,类型,联系人,手机号,地址,等级,来源\n");
        for (CusCustomer c : customerMapper.selectList(null)) {
            sb.append(line(c.getCustomerNo(), c.getName(), c.getType(), c.getContactName(), c.getPhone(), c.getAddress(), c.getLevel(), c.getSource()));
        }
        return sb.toString();
    }

    private String devicesCsv() {
        StringBuilder sb = new StringBuilder("设备编号,设备名称,客户ID,品牌,型号,SN,位置,保修开始,保修结束,状态\n");
        for (AstDevice d : deviceMapper.selectList(null)) {
            sb.append(line(d.getDeviceNo(), d.getName(), d.getCustomerId(), d.getBrand(), d.getModel(), d.getSn(),
                    d.getLocation(), d.getWarrantyStart(), d.getWarrantyEnd(), d.getStatus()));
        }
        return sb.toString();
    }

    private String ordersCsv() {
        StringBuilder sb = new StringBuilder("工单编号,客户ID,联系人,联系电话,故障分类,故障描述,优先级,来源,状态,预计金额,实际金额,创建时间,完成时间\n");
        for (WkoOrder o : orderMapper.selectList(null)) {
            sb.append(line(o.getOrderNo(), o.getCustomerId(), o.getContactName(), o.getContactPhone(), o.getFaultCategory(),
                    o.getFaultDesc(), o.getPriority(), o.getSource(), o.getStatus(), o.getEstimatedAmount(), o.getActualAmount(),
                    o.getCreatedAt(), o.getCompletedAt()));
        }
        return sb.toString();
    }

    private String quotesCsv() {
        StringBuilder sb = new StringBuilder("报价单号,工单ID,版本,状态,小计,优惠,税额,总额,创建时间\n");
        for (FinQuote q : quoteMapper.selectList(null)) {
            sb.append(line(q.getQuoteNo(), q.getOrderId(), q.getVersion(), q.getStatus(), q.getSubtotal(),
                    q.getDiscountAmount(), q.getTaxAmount(), q.getTotalAmount(), q.getCreatedAt()));
        }
        return sb.toString();
    }

    private String paymentsCsv() {
        StringBuilder sb = new StringBuilder("收款单号,工单ID,金额,方式,收款时间\n");
        for (FinPayment p : paymentMapper.selectList(null)) {
            sb.append(line(p.getPaymentNo(), p.getOrderId(), p.getAmount(), p.getMethod(), p.getPaidAt()));
        }
        return sb.toString();
    }
}
