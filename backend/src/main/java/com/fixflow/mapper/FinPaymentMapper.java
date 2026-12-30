package com.fixflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fixflow.entity.FinPayment;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

public interface FinPaymentMapper extends BaseMapper<FinPayment> {

    @Select("select coalesce(sum(amount), 0) from fin_payment where order_id = #{orderId}")
    BigDecimal sumPaidByOrder(@Param("orderId") Long orderId);

    @Select("select * from fin_payment where idempotency_key = #{key} limit 1")
    FinPayment selectByIdempotencyKey(@Param("key") String key);
}
