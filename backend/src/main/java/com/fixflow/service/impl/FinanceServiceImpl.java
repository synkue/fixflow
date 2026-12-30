package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.common.PageResult;
import com.fixflow.dto.*;
import com.fixflow.entity.*;
import com.fixflow.integration.PaymentChannel;
import com.fixflow.integration.PaymentChannelRegistry;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.BizNoService;
import com.fixflow.service.FinanceService;
import com.fixflow.service.NotificationService;
import com.fixflow.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FinanceServiceImpl implements FinanceService {
    private final FinQuoteMapper quoteMapper;
    private final FinQuoteItemMapper quoteItemMapper;
    private final FinPaymentMapper paymentMapper;
    private final FinRefundMapper refundMapper;
    private final WkoOrderMapper orderMapper;
    private final CusCustomerMapper customerMapper;
    private final SysUserMapper userMapper;
    private final WorkOrderService workOrderService;
    private final NotificationService notificationService;
    private final PaymentChannelRegistry paymentChannelRegistry;
    private final BizNoService bizNoService;

    private static final List<String> OFFLINE_METHODS = List.of("CASH", "BANK", "OTHER");

    // ------------------------- 报价 -------------------------

    @Override
    public PageResult<Map<String, Object>> quotes(long current, long size, String status, Long orderId, String keyword) {
        LambdaQueryWrapper<FinQuote> wrapper = new LambdaQueryWrapper<FinQuote>().orderByDesc(FinQuote::getCreatedAt);
        if (status != null && !status.isBlank()) {
            wrapper.eq(FinQuote::getStatus, status);
        }
        if (orderId != null) {
            wrapper.eq(FinQuote::getOrderId, orderId);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(FinQuote::getQuoteNo, keyword);
        }
        Page<FinQuote> page = quoteMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (FinQuote q : page.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", q.getId());
            m.put("quoteNo", q.getQuoteNo());
            m.put("orderId", q.getOrderId());
            WkoOrder order = orderMapper.selectById(q.getOrderId());
            m.put("orderNo", order == null ? null : order.getOrderNo());
            m.put("orderStatus", order == null ? null : order.getStatus());
            m.put("version", q.getVersion());
            m.put("status", q.getStatus());
            m.put("subtotal", q.getSubtotal());
            m.put("discountAmount", q.getDiscountAmount());
            m.put("taxRate", q.getTaxRate());
            m.put("taxAmount", q.getTaxAmount());
            m.put("totalAmount", q.getTotalAmount());
            m.put("remark", q.getRemark());
            m.put("createdAt", q.getCreatedAt());
            m.put("approvedAt", q.getApprovedAt());
            m.put("confirmedAt", q.getConfirmedAt());
            records.add(m);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Map<String, Object> quoteDetail(Long id) {
        FinQuote quote = quoteMapper.selectById(id);
        if (quote == null) {
            throw BizException.notFound("报价单不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("quote", quote);
        result.put("items", quoteItemMapper.selectList(new LambdaQueryWrapper<FinQuoteItem>().eq(FinQuoteItem::getQuoteId, id)));
        result.put("order", orderMapper.selectById(quote.getOrderId()));
        return result;
    }

    private BigDecimal scale(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional
    public FinQuote createQuote(QuoteCreateDTO dto) {
        WkoOrder order = orderMapper.selectById(dto.orderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!List.of(OrderStatus.IN_SERVICE, OrderStatus.PENDING_QUOTE, OrderStatus.PENDING_CONFIRM).contains(order.getStatus())) {
            throw new BizException(400, "当前工单状态为【" + OrderStatus.label(order.getStatus()) + "】，不允许创建报价");
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        List<BigDecimal[]> amounts = new ArrayList<>();
        for (QuoteItemDTO item : dto.items()) {
            BigDecimal qty = item.quantity() == null ? BigDecimal.ONE : item.quantity();
            BigDecimal price = item.unitPrice() == null ? BigDecimal.ZERO : item.unitPrice();
            if (qty.signum() <= 0) {
                throw new BizException(400, "报价项目数量必须大于 0");
            }
            if (price.signum() < 0) {
                throw new BizException(400, "报价项目单价不能为负数");
            }
            if (item.materialId() != null) {
                // 配件存在性由数据库外键语义与业务校验保证（此处仅校验非空编号）
                if (item.materialId() <= 0) {
                    throw new BizException(400, "配件 ID 无效");
                }
            }
            BigDecimal amount = scale(qty.multiply(price));
            amounts.add(new BigDecimal[]{qty, price, amount});
            subtotal = subtotal.add(amount);
        }
        subtotal = scale(subtotal);
        BigDecimal discount = dto.discountAmount() == null ? BigDecimal.ZERO : scale(dto.discountAmount());
        if (discount.signum() < 0) {
            throw new BizException(400, "优惠金额不能为负数");
        }
        if (discount.compareTo(subtotal) > 0) {
            throw new BizException(400, "优惠金额不能超过报价小计");
        }
        BigDecimal taxRate = dto.taxRate() == null ? BigDecimal.ZERO : dto.taxRate();
        if (taxRate.signum() < 0 || taxRate.compareTo(BigDecimal.ONE) > 0) {
            throw new BizException(400, "税率须在 0 到 1 之间");
        }
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal taxAmount = scale(taxable.multiply(taxRate));
        BigDecimal total = scale(taxable.add(taxAmount));

        FinQuote latest = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, dto.orderId()).orderByDesc(FinQuote::getVersion).last("limit 1"));
        int version = latest == null ? 1 : latest.getVersion() + 1;

        FinQuote quote = new FinQuote();
        quote.setOrderId(dto.orderId());
        quote.setQuoteNo(bizNoService.next("QT", 4));
        quote.setVersion(version);
        quote.setStatus("DRAFT");
        quote.setSubtotal(subtotal);
        quote.setDiscountAmount(discount);
        quote.setTaxRate(taxRate);
        quote.setTaxAmount(taxAmount);
        quote.setTotalAmount(total);
        quote.setRemark(dto.remark());
        quote.setCreatedBy(SecurityUtils.userId());
        quoteMapper.insert(quote);

        for (int i = 0; i < dto.items().size(); i++) {
            QuoteItemDTO item = dto.items().get(i);
            BigDecimal[] amt = amounts.get(i);
            FinQuoteItem entity = new FinQuoteItem();
            entity.setQuoteId(quote.getId());
            entity.setFeeType(item.feeType());
            entity.setName(item.name());
            entity.setMaterialId(item.materialId());
            entity.setQuantity(amt[0]);
            entity.setUnitPrice(amt[1]);
            entity.setAmount(amt[2]);
            entity.setRemark(item.remark());
            quoteItemMapper.insert(entity);
        }
        if (OrderStatus.IN_SERVICE.equals(order.getStatus())) {
            workOrderService.systemTransition(order.getId(), OrderStatus.IN_SERVICE, OrderStatus.PENDING_QUOTE, "已创建报价单 " + quote.getQuoteNo());
        } else if (OrderStatus.PENDING_CONFIRM.equals(order.getStatus())) {
            workOrderService.systemTransition(order.getId(), OrderStatus.PENDING_CONFIRM, OrderStatus.PENDING_QUOTE, "报价修订，创建新版本 " + quote.getQuoteNo());
        }
        return quote;
    }

    @Override
    @Transactional
    public void submitQuote(Long id) {
        FinQuote quote = requireQuote(id);
        if (!"DRAFT".equals(quote.getStatus())) {
            throw new BizException(400, "仅草稿状态的报价单可以提交审批");
        }
        quote.setStatus("PENDING_APPROVAL");
        quoteMapper.updateById(quote);
        notificationService.sendToRoles(List.of("FINANCE", "ADMIN", "BOSS"), "报价单待审批 " + quote.getQuoteNo(),
                "报价单 " + quote.getQuoteNo() + " 金额 " + quote.getTotalAmount() + " 元，等待审批。", "ORDER", "QUOTE", quote.getId());
    }

    private FinQuote requireQuote(Long id) {
        FinQuote quote = quoteMapper.selectById(id);
        if (quote == null) {
            throw BizException.notFound("报价单不存在");
        }
        return quote;
    }

    @Override
    @Transactional
    public void approveQuote(Long id) {
        FinQuote quote = requireQuote(id);
        if (!"PENDING_APPROVAL".equals(quote.getStatus())) {
            throw new BizException(400, "仅待审批状态的报价单可以审批");
        }
        quote.setStatus("APPROVED");
        quote.setApprovedBy(SecurityUtils.userId());
        quote.setApprovedAt(OffsetDateTime.now());
        quoteMapper.updateById(quote);
    }

    @Override
    @Transactional
    public void sendQuote(Long id) {
        FinQuote quote = requireQuote(id);
        if (!"APPROVED".equals(quote.getStatus())) {
            throw new BizException(400, "仅审批通过的报价单可以发送客户确认");
        }
        WkoOrder order = orderMapper.selectById(quote.getOrderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!OrderStatus.PENDING_QUOTE.equals(order.getStatus())) {
            throw new BizException(400, "工单当前状态为【" + OrderStatus.label(order.getStatus()) + "】，无法发送报价");
        }
        quote.setStatus("SENT");
        quote.setSentAt(OffsetDateTime.now());
        quoteMapper.updateById(quote);
        workOrderService.systemTransition(order.getId(), OrderStatus.PENDING_QUOTE, OrderStatus.PENDING_CONFIRM,
                "报价单 " + quote.getQuoteNo() + " 已发送客户确认");
        notificationService.sendToRoles(List.of("ADMIN", "BOSS", "DISPATCHER", "CUSTOMER_SERVICE"),
                "报价待客户确认 " + quote.getQuoteNo(),
                "工单 " + order.getOrderNo() + " 报价 " + quote.getTotalAmount() + " 元，等待客户确认。",
                "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void confirmQuote(Long id) {
        FinQuote quote = requireQuote(id);
        if (!"SENT".equals(quote.getStatus())) {
            throw new BizException(400, "仅已发送的报价单可以确认");
        }
        WkoOrder order = orderMapper.selectById(quote.getOrderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!OrderStatus.PENDING_CONFIRM.equals(order.getStatus())) {
            throw new BizException(400, "工单当前状态为【" + OrderStatus.label(order.getStatus()) + "】，无法确认报价");
        }
        quote.setStatus("CONFIRMED");
        quote.setConfirmedAt(OffsetDateTime.now());
        quoteMapper.updateById(quote);
        // 旧版本已确认的报价单标记为 SUPERSEDED
        List<FinQuote> others = quoteMapper.selectList(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, order.getId()).eq(FinQuote::getStatus, "CONFIRMED").ne(FinQuote::getId, id));
        for (FinQuote other : others) {
            other.setStatus("SUPERSEDED");
            quoteMapper.updateById(other);
        }
        workOrderService.systemTransition(order.getId(), OrderStatus.PENDING_CONFIRM, OrderStatus.IN_SERVICE,
                "客户已确认报价 " + quote.getQuoteNo() + "，继续维修");
        notificationService.sendToRoles(List.of("ADMIN", "SUPERVISOR", "TECHNICIAN"),
                "客户已确认报价 " + quote.getQuoteNo(),
                "工单 " + order.getOrderNo() + " 报价已确认（" + quote.getTotalAmount() + " 元），请继续维修并提交复核。",
                "ORDER", "ORDER", order.getId());
    }

    @Override
    @Transactional
    public void rejectQuote(Long id, String reason) {
        FinQuote quote = requireQuote(id);
        if (!"SENT".equals(quote.getStatus())) {
            throw new BizException(400, "仅已发送的报价单可以拒绝");
        }
        WkoOrder order = orderMapper.selectById(quote.getOrderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!OrderStatus.PENDING_CONFIRM.equals(order.getStatus())) {
            throw new BizException(400, "工单当前状态不允许拒绝报价");
        }
        quote.setStatus("REJECTED");
        quote.setRemark((quote.getRemark() == null ? "" : quote.getRemark()) + "（客户拒绝：" + (reason == null ? "未说明" : reason) + "）");
        quoteMapper.updateById(quote);
        workOrderService.systemTransition(order.getId(), OrderStatus.PENDING_CONFIRM, OrderStatus.PENDING_QUOTE,
                "客户拒绝报价：" + (reason == null ? "未说明" : reason));
    }

    // ------------------------- 收款 -------------------------

    private BigDecimal payableOf(Long orderId) {
        FinQuote quote = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, orderId).eq(FinQuote::getStatus, "CONFIRMED")
                .orderByDesc(FinQuote::getVersion).last("limit 1"));
        return quote == null ? BigDecimal.ZERO : quote.getTotalAmount();
    }

    @Override
    @Transactional
    public FinPayment createPayment(PaymentCreateDTO dto) {
        FinPayment existing = paymentMapper.selectByIdempotencyKey(dto.idempotencyKey());
        if (existing != null) {
            return existing;
        }
        // 锁定工单行，保证收款/完成并发安全
        WkoOrder order = orderMapper.selectByIdForUpdate(dto.orderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        if (!OrderStatus.PENDING_PAYMENT.equals(order.getStatus())) {
            throw new BizException(400, "工单当前状态为【" + OrderStatus.label(order.getStatus()) + "】，不允许登记收款");
        }
        FinQuote quote = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, order.getId()).eq(FinQuote::getStatus, "CONFIRMED")
                .orderByDesc(FinQuote::getVersion).last("limit 1"));
        if (quote == null) {
            throw new BizException(400, "工单尚无已确认的报价单，无法登记收款");
        }
        if (dto.quoteId() != null && !dto.quoteId().equals(quote.getId())) {
            throw new BizException(400, "所选报价单不是该工单当前有效的已确认报价");
        }
        BigDecimal payable = quote.getTotalAmount();
        BigDecimal paidNet = paymentMapper.sumPaidByOrder(order.getId()).subtract(refundMapper.sumRefundedByOrder(order.getId()));
        BigDecimal remaining = payable.subtract(paidNet);
        if (remaining.signum() <= 0) {
            throw new BizException(400, "该工单已收清款项，无需重复收款");
        }
        BigDecimal amount = scale(dto.amount());
        if (amount.compareTo(remaining) > 0) {
            throw new BizException(400, "收款金额超过未收金额 " + remaining + " 元");
        }
        String method = dto.method().toUpperCase();
        String channelTradeNo = null;
        if (!OFFLINE_METHODS.contains(method)) {
            PaymentChannel channel = paymentChannelRegistry.get(method);
            if (channel == null) {
                throw new BizException(400, "不支持的收款方式");
            }
            PaymentChannel.ChannelResult result = channel.pay(new PaymentChannel.ChannelRequest(order.getOrderNo(), amount, "维修服务费"));
            if (!result.success()) {
                throw new BizException(400, result.message());
            }
            channelTradeNo = result.channelTradeNo();
        }
        FinPayment payment = new FinPayment();
        payment.setOrderId(order.getId());
        payment.setQuoteId(quote.getId());
        payment.setPaymentNo(bizNoService.next("PAY", 4));
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setIdempotencyKey(dto.idempotencyKey());
        payment.setChannelTradeNo(channelTradeNo);
        payment.setRemark(dto.remark() == null && OFFLINE_METHODS.contains(method) ? "线下收款登记" : dto.remark());
        payment.setOperatorId(SecurityUtils.userId());
        payment.setPaidAt(OffsetDateTime.now());
        try {
            paymentMapper.insert(payment);
        } catch (DuplicateKeyException e) {
            FinPayment dup = paymentMapper.selectByIdempotencyKey(dto.idempotencyKey());
            if (dup != null) {
                return dup;
            }
            throw e;
        }
        BigDecimal newPaidNet = paidNet.add(amount);
        if (newPaidNet.compareTo(payable) >= 0) {
            workOrderService.complete(order.getId());
        } else {
            notificationService.sendToRoles(List.of("FINANCE"), "工单部分收款 " + order.getOrderNo(),
                    "工单 " + order.getOrderNo() + " 已收款 " + amount + " 元，剩余未收 " + payable.subtract(newPaidNet) + " 元。",
                    "ORDER", "ORDER", order.getId());
        }
        return payment;
    }

    @Override
    @Transactional
    public FinRefund createRefund(RefundCreateDTO dto) {
        FinRefund existing = refundMapper.selectByIdempotencyKey(dto.idempotencyKey());
        if (existing != null) {
            return existing;
        }
        FinPayment payment = paymentMapper.selectById(dto.paymentId());
        if (payment == null) {
            throw BizException.notFound("收款记录不存在");
        }
        WkoOrder order = orderMapper.selectByIdForUpdate(payment.getOrderId());
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        BigDecimal refunded = refundMapper.sumRefundedByPayment(payment.getId());
        BigDecimal refundable = payment.getAmount().subtract(refunded);
        BigDecimal amount = scale(dto.amount());
        if (amount.compareTo(refundable) > 0) {
            throw new BizException(400, "退款金额超过可退金额 " + refundable + " 元");
        }
        FinRefund refund = new FinRefund();
        refund.setPaymentId(payment.getId());
        refund.setOrderId(order.getId());
        refund.setRefundNo(bizNoService.next("REF", 4));
        refund.setAmount(amount);
        refund.setReason(dto.reason());
        refund.setStatus("SUCCESS");
        refund.setIdempotencyKey(dto.idempotencyKey());
        refund.setOperatorId(SecurityUtils.userId());
        try {
            refundMapper.insert(refund);
        } catch (DuplicateKeyException e) {
            FinRefund dup = refundMapper.selectByIdempotencyKey(dto.idempotencyKey());
            if (dup != null) {
                return dup;
            }
            throw e;
        }
        // 若已完成工单退款后未收足款项，则回到待收款
        if (OrderStatus.COMPLETED.equals(order.getStatus())) {
            BigDecimal payable = payableOf(order.getId());
            BigDecimal paidNet = paymentMapper.sumPaidByOrder(order.getId()).subtract(refundMapper.sumRefundedByOrder(order.getId()));
            if (paidNet.compareTo(payable) < 0) {
                workOrderService.systemTransition(order.getId(), OrderStatus.COMPLETED, OrderStatus.PENDING_PAYMENT,
                        "登记退款 " + refund.getRefundNo() + " 后款项未结清，重新进入待收款");
            }
        }
        notificationService.sendToRoles(List.of("FINANCE", "ADMIN", "BOSS"), "退款登记 " + refund.getRefundNo(),
                "工单 " + order.getOrderNo() + " 已登记退款 " + amount + " 元，原因：" + (dto.reason() == null ? "未说明" : dto.reason()),
                "ORDER", "REFUND", refund.getId());
        return refund;
    }

    @Override
    public PageResult<FinPayment> payments(long current, long size, Long orderId, String method) {
        LambdaQueryWrapper<FinPayment> wrapper = new LambdaQueryWrapper<FinPayment>().orderByDesc(FinPayment::getPaidAt);
        if (orderId != null) {
            wrapper.eq(FinPayment::getOrderId, orderId);
        }
        if (method != null && !method.isBlank()) {
            wrapper.eq(FinPayment::getMethod, method);
        }
        Page<FinPayment> page = paymentMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResult<FinRefund> refunds(long current, long size, Long orderId) {
        LambdaQueryWrapper<FinRefund> wrapper = new LambdaQueryWrapper<FinRefund>().orderByDesc(FinRefund::getCreatedAt);
        if (orderId != null) {
            wrapper.eq(FinRefund::getOrderId, orderId);
        }
        Page<FinRefund> page = refundMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Map<String, Object> orderFinance(Long orderId) {
        WkoOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        FinQuote confirmed = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, orderId).in(FinQuote::getStatus, List.of("CONFIRMED", "SUPERSEDED"))
                .orderByDesc(FinQuote::getVersion).last("limit 1"));
        // 仅取当前 CONFIRMED 版本作为应收依据
        FinQuote current = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, orderId).eq(FinQuote::getStatus, "CONFIRMED")
                .orderByDesc(FinQuote::getVersion).last("limit 1"));
        BigDecimal payable = current == null ? BigDecimal.ZERO : current.getTotalAmount();
        BigDecimal paid = paymentMapper.sumPaidByOrder(orderId);
        BigDecimal refunded = refundMapper.sumRefundedByOrder(orderId);
        BigDecimal outstanding = payable.subtract(paid).add(refunded);
        if (outstanding.signum() < 0) {
            outstanding = BigDecimal.ZERO;
        }
        result.put("orderId", orderId);
        result.put("orderNo", order.getOrderNo());
        result.put("orderStatus", order.getStatus());
        result.put("quote", current != null ? current : confirmed);
        result.put("payable", payable);
        result.put("paid", paid);
        result.put("refunded", refunded);
        result.put("outstanding", scale(outstanding));
        result.put("payments", paymentMapper.selectList(new LambdaQueryWrapper<FinPayment>()
                .eq(FinPayment::getOrderId, orderId).orderByDesc(FinPayment::getPaidAt)));
        result.put("refunds", refundMapper.selectList(new LambdaQueryWrapper<FinRefund>()
                .eq(FinRefund::getOrderId, orderId).orderByDesc(FinRefund::getCreatedAt)));
        result.put("quotes", quoteMapper.selectList(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, orderId).orderByDesc(FinQuote::getVersion)));
        return result;
    }

    @Override
    public List<Map<String, Object>> reconciliation(OffsetDateTime start, OffsetDateTime end) {
        OffsetDateTime from = start == null ? OffsetDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0) : start;
        OffsetDateTime to = end == null ? from.plusMonths(1) : end;
        List<FinPayment> payments = paymentMapper.selectList(new LambdaQueryWrapper<FinPayment>()
                .ge(FinPayment::getPaidAt, from).lt(FinPayment::getPaidAt, to));
        List<FinRefund> refunds = refundMapper.selectList(new LambdaQueryWrapper<FinRefund>()
                .ge(FinRefund::getCreatedAt, from).lt(FinRefund::getCreatedAt, to));
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        Map<LocalDate, Map<String, Object>> days = new TreeMap<>();
        for (FinPayment p : payments) {
            LocalDate day = p.getPaidAt().toLocalDate();
            Map<String, Object> m = days.computeIfAbsent(day, this::newDay);
            m.put("paymentAmount", ((BigDecimal) m.get("paymentAmount")).add(p.getAmount()));
            m.put("netAmount", ((BigDecimal) m.get("netAmount")).add(p.getAmount()));
            m.put("paymentCount", (int) m.get("paymentCount") + 1);
            m.put("date", fmt.format(day));
        }
        for (FinRefund r : refunds) {
            LocalDate day = r.getCreatedAt().toLocalDate();
            Map<String, Object> m = days.computeIfAbsent(day, this::newDay);
            m.put("refundAmount", ((BigDecimal) m.get("refundAmount")).add(r.getAmount()));
            m.put("netAmount", ((BigDecimal) m.get("netAmount")).subtract(r.getAmount()));
            m.put("refundCount", (int) m.get("refundCount") + 1);
            m.put("date", fmt.format(day));
        }
        return new ArrayList<>(days.values());
    }

    private Map<String, Object> newDay(LocalDate day) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("date", day.toString());
        m.put("paymentAmount", BigDecimal.ZERO);
        m.put("refundAmount", BigDecimal.ZERO);
        m.put("netAmount", BigDecimal.ZERO);
        m.put("paymentCount", 0);
        m.put("refundCount", 0);
        return m;
    }

    @Override
    public List<Map<String, Object>> paymentChannels() {
        return paymentChannelRegistry.status();
    }
}
