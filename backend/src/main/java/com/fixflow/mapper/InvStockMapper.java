package com.fixflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fixflow.entity.InvStock;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface InvStockMapper extends BaseMapper<InvStock> {

    @Insert("insert into inv_stock (tenant_id, material_id, warehouse_id, location, quantity) " +
            "values (#{tenantId}, #{materialId}, #{warehouseId}, #{location}, 0) " +
            "on conflict (tenant_id, material_id, warehouse_id) do nothing")
    int insertIfAbsent(@Param("tenantId") Long tenantId, @Param("materialId") Long materialId,
                       @Param("warehouseId") Long warehouseId, @Param("location") String location);

    @Select("select * from inv_stock where material_id = #{materialId} and warehouse_id = #{warehouseId} for update")
    InvStock selectForUpdate(@Param("materialId") Long materialId, @Param("warehouseId") Long warehouseId);

    @Update("update inv_stock set quantity = #{quantity}, updated_at = now() where id = #{id}")
    int updateQuantity(@Param("id") Long id, @Param("quantity") Integer quantity);

    @Update("update inv_stock set location = #{location}, updated_at = now() where id = #{id}")
    int updateLocation(@Param("id") Long id, @Param("location") String location);
}
