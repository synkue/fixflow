package com.fixflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fixflow.entity.FinRefund;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

public interface FinRefundMapper extends BaseMapper<FinRefund> {

    @Select("select coalesce(sum(amount), 0) from fin_refund where order_id = #{orderId}")
    BigDecimal sumRefundedByOrder(@Param("orderId") Long orderId);

    @Select("select coalesce(sum(amount), 0) from fin_refund where payment_id = #{paymentId}")
    BigDecimal sumRefundedByPayment(@Param("paymentId") Long paymentId);

    @Select("select * from fin_refund where idempotency_key = #{key} limit 1")
    FinRefund selectByIdempotencyKey(@Param("key") String key);
}
