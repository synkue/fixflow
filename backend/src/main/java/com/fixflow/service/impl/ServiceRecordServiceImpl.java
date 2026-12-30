package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.dto.PhotoDTO;
import com.fixflow.dto.ServiceRecordDTO;
import com.fixflow.dto.SignatureDTO;
import com.fixflow.entity.SrvCustomerSignature;
import com.fixflow.entity.SrvRecord;
import com.fixflow.entity.SrvRecordAttachment;
import com.fixflow.entity.WkoOrder;
import com.fixflow.mapper.SrvCustomerSignatureMapper;
import com.fixflow.mapper.SrvRecordAttachmentMapper;
import com.fixflow.mapper.SrvRecordMapper;
import com.fixflow.security.LoginUser;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.ServiceRecordService;
import com.fixflow.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ServiceRecordServiceImpl implements ServiceRecordService {
    private static final List<String> STAFF_ROLES = List.of("ADMIN", "BOSS", "SUPERVISOR", "DISPATCHER");

    private final SrvRecordMapper recordMapper;
    private final SrvRecordAttachmentMapper attachmentMapper;
    private final SrvCustomerSignatureMapper signatureMapper;
    private final WorkOrderService workOrderService;
    private final com.fixflow.mapper.WkoOrderMapper orderMapper;

    private void assertCanOperate(WkoOrder order) {
        LoginUser user = SecurityUtils.current();
        boolean staff = user.getRoles() != null && user.getRoles().stream().anyMatch(STAFF_ROLES::contains);
        if (staff) {
            return;
        }
        if (!user.getUserId().equals(order.getTechnicianId())) {
            throw BizException.forbidden("只能填写分配给自己的工单服务记录");
        }
    }

    private SrvRecord getOrCreate(WkoOrder order) {
        SrvRecord record = recordMapper.selectOne(new LambdaQueryWrapper<SrvRecord>()
                .eq(SrvRecord::getOrderId, order.getId()).last("limit 1"));
        if (record == null) {
            record = new SrvRecord();
            record.setOrderId(order.getId());
            record.setTechnicianId(order.getTechnicianId() == null ? SecurityUtils.userId() : order.getTechnicianId());
            recordMapper.insert(record);
        }
        return record;
    }

    @Override
    public Map<String, Object> getByOrder(Long orderId) {
        WkoOrder order = workOrderService.requireVisible(orderId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        SrvRecord record = recordMapper.selectOne(new LambdaQueryWrapper<SrvRecord>()
                .eq(SrvRecord::getOrderId, orderId).last("limit 1"));
        result.put("record", record);
        result.put("attachments", attachmentMapper.selectList(new LambdaQueryWrapper<SrvRecordAttachment>()
                .eq(SrvRecordAttachment::getOrderId, orderId).orderByAsc(SrvRecordAttachment::getCreatedAt)));
        result.put("signature", signatureMapper.selectOne(new LambdaQueryWrapper<SrvCustomerSignature>()
                .eq(SrvCustomerSignature::getOrderId, orderId).last("limit 1")));
        return result;
    }

    @Override
    @Transactional
    public SrvRecord saveRecord(Long orderId, ServiceRecordDTO dto) {
        WkoOrder order = workOrderService.requireVisible(orderId);
        assertCanOperate(order);
        if (OrderStatus.isTerminal(order.getStatus()) || OrderStatus.CANCELLED.equals(order.getStatus())) {
            throw new BizException(400, "已结束的工单不能修改服务记录");
        }
        if (OrderStatus.PENDING_AUDIT.equals(order.getStatus()) || OrderStatus.PENDING_DISPATCH.equals(order.getStatus())
                || OrderStatus.PENDING_ACCEPT.equals(order.getStatus()) || OrderStatus.ACCEPTED.equals(order.getStatus())
                || OrderStatus.PENDING_VISIT.equals(order.getStatus())) {
            throw new BizException(400, "请先到达现场签到后再填写服务记录");
        }
        SrvRecord record = getOrCreate(order);
        record.setFaultDiagnosis(dto.faultDiagnosis());
        record.setRepairSteps(dto.repairSteps());
        record.setResult(dto.result());
        if (record.getArrivalAt() == null) {
            record.setArrivalAt(OffsetDateTime.now());
        }
        if (record.getStartAt() == null) {
            record.setStartAt(OffsetDateTime.now());
        }
        recordMapper.updateById(record);
        return record;
    }

    @Override
    @Transactional
    public void addPhoto(Long orderId, PhotoDTO dto) {
        WkoOrder order = workOrderService.requireVisible(orderId);
        assertCanOperate(order);
        if (!List.of("BEFORE", "DURING", "AFTER").contains(dto.stage())) {
            throw new BizException(400, "照片阶段只能是 BEFORE / DURING / AFTER");
        }
        SrvRecord record = getOrCreate(order);
        SrvRecordAttachment attachment = new SrvRecordAttachment();
        attachment.setOrderId(orderId);
        attachment.setRecordId(record.getId());
        attachment.setStage(dto.stage());
        attachment.setUrl(dto.url());
        attachment.setFileName(dto.fileName());
        attachmentMapper.insert(attachment);
    }

    @Override
    @Transactional
    public void saveSignature(Long orderId, SignatureDTO dto) {
        WkoOrder order = workOrderService.requireVisible(orderId);
        assertCanOperate(order);
        if (dto.signatureData().length() > 800_000) {
            throw new BizException(400, "签名数据过大");
        }
        if (!dto.signatureData().startsWith("data:image/")) {
            throw new BizException(400, "签名数据格式不正确");
        }
        SrvCustomerSignature signature = signatureMapper.selectOne(new LambdaQueryWrapper<SrvCustomerSignature>()
                .eq(SrvCustomerSignature::getOrderId, orderId).last("limit 1"));
        if (signature == null) {
            signature = new SrvCustomerSignature();
            signature.setOrderId(orderId);
            signature.setSignerName(dto.signerName());
            signature.setSignatureData(dto.signatureData());
            signature.setSignedAt(OffsetDateTime.now());
            signatureMapper.insert(signature);
        } else {
            signature.setSignerName(dto.signerName());
            signature.setSignatureData(dto.signatureData());
            signature.setSignedAt(OffsetDateTime.now());
            signatureMapper.updateById(signature);
        }
        OffsetDateTime signedAt = OffsetDateTime.now();
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WkoOrder> uw =
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WkoOrder>()
                        .eq(WkoOrder::getId, orderId)
                        .set(WkoOrder::getSignName, dto.signerName())
                        .set(WkoOrder::getSignedAt, signedAt);
        orderMapper.update(null, uw);
    }

    @Override
    @Transactional
    public void finishService(Long orderId) {
        WkoOrder order = workOrderService.requireVisible(orderId);
        assertCanOperate(order);
        SrvRecord record = getOrCreate(order);
        OffsetDateTime now = OffsetDateTime.now();
        if (record.getFinishAt() == null) {
            record.setFinishAt(now);
        }
        record.setLeaveAt(now);
        recordMapper.updateById(record);
        if (OrderStatus.IN_SERVICE.equals(order.getStatus())) {
            workOrderService.submitReview(orderId);
        }
    }
}
