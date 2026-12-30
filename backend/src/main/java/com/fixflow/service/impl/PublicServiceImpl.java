package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.common.SvgCaptcha;
import com.fixflow.dto.PublicQueryDTO;
import com.fixflow.dto.PublicRepairDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.service.BizNoService;
import com.fixflow.service.FileService;
import com.fixflow.service.NotificationService;
import com.fixflow.service.PublicService;
import com.fixflow.tenant.TenantContext;
import com.fixflow.vo.PublicProgressVO;
import com.fixflow.vo.PublicRepairVO;
import com.fixflow.integration.SmsSender;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PublicServiceImpl implements PublicService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TntTenantMapper tenantMapper;
    private final CusCustomerMapper customerMapper;
    private final AstDeviceMapper deviceMapper;
    private final AstDeviceCategoryMapper categoryMapper;
    private final WkoOrderMapper orderMapper;
    private final WkoOrderStatusLogMapper statusLogMapper;
    private final WkoOrderAttachmentMapper attachmentMapper;
    private final NotificationService notificationService;
    private final BizNoService bizNoService;
    private final FileService fileService;
    private final SmsSender smsSender;
    private final StringRedisTemplate redisTemplate;
    private final TransactionTemplate transactionTemplate;

    @Value("${fixflow.public.repair-rate-limit-per-minute:10}")
    private int repairRateLimit;
    @Value("${fixflow.public.captcha-expire-seconds:300}")
    private long captchaExpireSeconds;

    private TntTenant requireTenant(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(400, "缺少企业编码");
        }
        TntTenant tenant = tenantMapper.selectOne(new LambdaQueryWrapper<TntTenant>()
                .eq(TntTenant::getCode, code.trim().toLowerCase()).last("limit 1"));
        if (tenant == null) {
            throw BizException.notFound("企业不存在");
        }
        if (!"ACTIVE".equals(tenant.getStatus())) {
            throw new BizException(400, "该企业当前未启用在线报修服务");
        }
        if (tenant.getPlanExpiresAt() != null && tenant.getPlanExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new BizException(400, "该企业服务已到期，暂无法在线报修");
        }
        return tenant;
    }

    private void rateLimit(String key, int limit) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofMinutes(1));
        }
        if (count != null && count > limit) {
            throw new BizException(429, "操作过于频繁，请稍后再试");
        }
    }

    @Override
    public Map<String, Object> tenantInfo(String tenantCode) {
        TntTenant tenant = requireTenant(tenantCode);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", tenant.getName());
        result.put("code", tenant.getCode());
        result.put("logo", tenant.getLogo());
        result.put("contactPhone", tenant.getContactPhone());
        result.put("address", tenant.getAddress());
        return result;
    }

    @Override
    public Map<String, Object> captcha() {
        int a = RANDOM.nextInt(9) + 1;
        int b = RANDOM.nextInt(9) + 1;
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set("public:captcha:" + captchaId, String.valueOf(a + b), Duration.ofSeconds(captchaExpireSeconds));
        String svg = SvgCaptcha.render(a + " + " + b + " = ?");
        String base64 = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("captchaId", captchaId);
        result.put("captchaImage", "data:image/svg+xml;base64," + base64);
        result.put("expireSeconds", captchaExpireSeconds);
        return result;
    }

    private void verifyCaptcha(String captchaId, String captchaCode) {
        if (captchaId == null || captchaId.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            throw new BizException(400, "请输入图形验证码");
        }
        String key = "public:captcha:" + captchaId;
        String expected = redisTemplate.opsForValue().get(key);
        if (expected == null) {
            throw new BizException(400, "验证码已过期，请点击图片刷新");
        }
        if (!expected.equals(captchaCode.trim())) {
            throw new BizException(400, "验证码不正确");
        }
        redisTemplate.delete(key);
    }

    @Override
    public PublicRepairVO submitRepair(String tenantCode, PublicRepairDTO dto, String ip) {
        TntTenant tenant = requireTenant(tenantCode);
        rateLimit("public:repair:" + tenant.getCode() + ":" + ip, repairRateLimit);
        verifyCaptcha(dto.captchaId(), dto.captchaCode());
        String phone = dto.phone().trim();
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            throw new BizException(400, "手机号格式不正确");
        }
        return TenantContext.callWith(tenant.getId(), () -> transactionTemplate.execute(status -> {
            CusCustomer customer = customerMapper.selectOne(new LambdaQueryWrapper<CusCustomer>()
                    .eq(CusCustomer::getPhone, phone).last("limit 1"));
            if (customer == null) {
                customer = new CusCustomer();
                customer.setCustomerNo(bizNoService.next("CUS", 4));
                customer.setName(dto.name().trim());
                customer.setType("PERSONAL");
                customer.setContactName(dto.name().trim());
                customer.setPhone(phone);
                customer.setAddress(dto.address());
                customer.setLevel("NORMAL");
                customer.setSource("在线报修");
                customerMapper.insert(customer);
            }
            AstDevice device = null;
            if (dto.deviceId() != null) {
                device = deviceMapper.selectById(dto.deviceId());
                if (device == null) {
                    throw new BizException(400, "所选设备不存在");
                }
                if (!device.getCustomerId().equals(customer.getId())) {
                    throw new BizException(400, "所选设备不属于该手机号对应的客户");
                }
            } else if (dto.deviceType() != null && !dto.deviceType().isBlank()) {
                device = new AstDevice();
                device.setCustomerId(customer.getId());
                device.setDeviceNo(bizNoService.next("DEV", 4));
                String type = dto.deviceType().trim();
                String model = dto.deviceModel() == null ? "" : dto.deviceModel().trim();
                device.setName((type + " " + model).trim());
                device.setModel(model.isEmpty() ? null : model);
                device.setLocation(dto.address().trim());
                device.setStatus("NORMAL");
                AstDeviceCategory category = categoryMapper.selectOne(new LambdaQueryWrapper<AstDeviceCategory>()
                        .and(w -> w.like(AstDeviceCategory::getName, type).or().eq(AstDeviceCategory::getCode, type))
                        .last("limit 1"));
                if (category != null) {
                    device.setCategoryId(category.getId());
                }
                deviceMapper.insert(device);
            }
            String urgency = dto.urgency() == null ? "NORMAL" : dto.urgency();
            String priority = switch (urgency) {
                case "URGENT" -> "URGENT";
                case "HIGH" -> "HIGH";
                case "LOW" -> "LOW";
                default -> "NORMAL";
            };
            OffsetDateTime now = OffsetDateTime.now();
            WkoOrder order = new WkoOrder();
            order.setOrderNo(bizNoService.next("WO", 4));
            order.setCustomerId(customer.getId());
            order.setContactName(dto.name().trim());
            order.setContactPhone(phone);
            order.setDeviceId(device == null ? null : device.getId());
            order.setServiceAddress(dto.address().trim());
            order.setFaultCategory(dto.faultCategory());
            order.setFaultDesc(dto.faultDesc());
            order.setPriority(priority);
            order.setSource("ONLINE");
            order.setAppointmentTime(dto.appointmentTime());
            order.setStatus(OrderStatus.PENDING_AUDIT);
            order.setSlaDeadline(now.plusHours("URGENT".equals(priority) ? 2 : "HIGH".equals(priority) ? 4 : "LOW".equals(priority) ? 48 : 24));
            order.setQueryToken(UUID.randomUUID().toString().replace("-", ""));
            order.setReviewInvited(0);
            orderMapper.insert(order);

            WkoOrderStatusLog log = new WkoOrderStatusLog();
            log.setOrderId(order.getId());
            log.setToStatus(OrderStatus.PENDING_AUDIT);
            log.setOperatorName("客户在线报修");
            log.setReason("在线提交报修");
            statusLogMapper.insert(log);

            if (dto.images() != null) {
                int count = 0;
                for (String url : dto.images()) {
                    if (url == null || url.isBlank() || count >= 6) {
                        continue;
                    }
                    if (url.length() > 480 || !(url.startsWith("http://") || url.startsWith("https://"))) {
                        continue;
                    }
                    WkoOrderAttachment attachment = new WkoOrderAttachment();
                    attachment.setOrderId(order.getId());
                    attachment.setType("IMAGE");
                    attachment.setUrl(url);
                    attachment.setFileName("客户上传图片");
                    attachmentMapper.insert(attachment);
                    count++;
                }
            }
            notificationService.sendToRoles(List.of("ADMIN", "BOSS", "SUPERVISOR", "DISPATCHER", "CUSTOMER_SERVICE"),
                    "新在线报修 " + order.getOrderNo(),
                    dto.name() + "（" + phone + "）提交了报修：" + dto.faultDesc(), "ORDER", "ORDER", order.getId());
            return new PublicRepairVO(order.getOrderNo(), order.getQueryToken(), OrderStatus.PENDING_AUDIT,
                    OrderStatus.label(OrderStatus.PENDING_AUDIT), "报修提交成功，请妥善保存工单号和查询凭证");
        }));
    }

    @Override
    public PublicProgressVO queryProgress(String tenantCode, PublicQueryDTO dto) {
        TntTenant tenant = requireTenant(tenantCode);
        TntTenant finalTenant = tenant;
        rateLimit("public:query:" + tenant.getCode() + ":" + dto.ticketNo(), 30);
        return TenantContext.callWith(finalTenant.getId(), () -> {
            WkoOrder order = orderMapper.selectOne(new LambdaQueryWrapper<WkoOrder>()
                    .eq(WkoOrder::getOrderNo, dto.ticketNo().trim()).last("limit 1"));
            if (order == null) {
                throw BizException.notFound("未查询到该报修工单，请核对工单号");
            }
            if (dto.queryToken() == null || dto.queryToken().isBlank()) {
                if (dto.smsCode() != null && !dto.smsCode().isBlank()) {
                    if (!smsSender.isConfigured()) {
                        throw new BizException(503, "短信服务未配置，请使用报修成功时提供的查询凭证查询进度");
                    }
                    throw new BizException(503, "短信验证码通道尚未对接，请使用报修查询凭证");
                }
                throw new BizException(400, "请输入报修成功时提供的查询凭证");
            }
            if (order.getQueryToken() == null || !MessageDigest.isEqual(
                    order.getQueryToken().getBytes(StandardCharsets.UTF_8),
                    dto.queryToken().trim().getBytes(StandardCharsets.UTF_8))) {
                throw BizException.forbidden("查询凭证不正确");
            }
            PublicProgressVO vo = new PublicProgressVO();
            vo.setTicketNo(order.getOrderNo());
            vo.setStatus(order.getStatus());
            vo.setStatusLabel(OrderStatus.label(order.getStatus()));
            vo.setFaultCategory(order.getFaultCategory());
            vo.setFaultDesc(order.getFaultDesc());
            vo.setCreatedAt(order.getCreatedAt());
            vo.setCompletedAt(order.getCompletedAt());
            List<PublicProgressVO.TimelineItem> timeline = new ArrayList<>();
            for (WkoOrderStatusLog l : statusLogMapper.selectList(new LambdaQueryWrapper<WkoOrderStatusLog>()
                    .eq(WkoOrderStatusLog::getOrderId, order.getId()).orderByAsc(WkoOrderStatusLog::getCreatedAt))) {
                PublicProgressVO.TimelineItem item = new PublicProgressVO.TimelineItem();
                item.setStatus(l.getToStatus());
                item.setStatusLabel(OrderStatus.label(l.getToStatus()));
                item.setReason(l.getReason());
                item.setTime(l.getCreatedAt());
                timeline.add(item);
            }
            vo.setTimeline(timeline);
            return vo;
        });
    }

    @Override
    public Map<String, Object> deviceInfo(String tenantCode, String deviceNo) {
        TntTenant tenant = requireTenant(tenantCode);
        return TenantContext.callWith(tenant.getId(), () -> {
            AstDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<AstDevice>()
                    .eq(AstDevice::getDeviceNo, deviceNo).last("limit 1"));
            if (device == null) {
                throw BizException.notFound("设备不存在");
            }
            CusCustomer customer = customerMapper.selectById(device.getCustomerId());
            AstDeviceCategory category = device.getCategoryId() == null ? null : categoryMapper.selectById(device.getCategoryId());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("deviceId", device.getId());
            result.put("deviceNo", device.getDeviceNo());
            result.put("name", device.getName());
            result.put("brand", device.getBrand());
            result.put("model", device.getModel());
            result.put("categoryName", category == null ? null : category.getName());
            result.put("warrantyStart", device.getWarrantyStart());
            result.put("warrantyEnd", device.getWarrantyEnd());
            result.put("status", device.getStatus());
            result.put("location", device.getLocation());
            if (customer != null) {
                String cname = customer.getName();
                result.put("customerMasked", cname == null || cname.isEmpty() ? "" :
                        cname.substring(0, 1) + "*".repeat(Math.max(1, cname.length() - 1)));
            }
            return result;
        });
    }

    @Override
    public Map<String, Object> uploadImage(String tenantCode, String ip, MultipartFile file) {
        TntTenant tenant = requireTenant(tenantCode);
        rateLimit("public:upload:" + tenant.getCode() + ":" + ip, 30);
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择图片");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!(name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".gif") || name.endsWith(".webp"))) {
            throw new BizException(400, "仅支持 jpg / png / gif / webp 图片");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BizException(400, "图片大小不能超过 5MB");
        }
        return fileService.upload(file, "public");
    }
}
