package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.*;
import com.fixflow.entity.FinPayment;
import com.fixflow.entity.FinQuote;
import com.fixflow.entity.FinRefund;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public interface FinanceService {
    PageResult<Map<String, Object>> quotes(long current, long size, String status, Long orderId, String keyword);

    Map<String, Object> quoteDetail(Long id);

    FinQuote createQuote(QuoteCreateDTO dto);

    void submitQuote(Long id);

    void approveQuote(Long id);

    void sendQuote(Long id);

    void confirmQuote(Long id);

    void rejectQuote(Long id, String reason);

    FinPayment createPayment(PaymentCreateDTO dto);

    FinRefund createRefund(RefundCreateDTO dto);

    PageResult<FinPayment> payments(long current, long size, Long orderId, String method);

    PageResult<FinRefund> refunds(long current, long size, Long orderId);

    Map<String, Object> orderFinance(Long orderId);

    List<Map<String, Object>> reconciliation(OffsetDateTime start, OffsetDateTime end);

    List<Map<String, Object>> paymentChannels();
}
