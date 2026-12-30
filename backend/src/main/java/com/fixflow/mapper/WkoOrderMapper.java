package com.fixflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fixflow.entity.WkoOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface WkoOrderMapper extends BaseMapper<WkoOrder> {
    @Select("select * from wko_order where id = #{id} for update")
    WkoOrder selectByIdForUpdate(@Param("id") Long id);
}
