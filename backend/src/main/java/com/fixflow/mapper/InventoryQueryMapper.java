package com.fixflow.mapper;

import com.fixflow.vo.StockVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface InventoryQueryMapper {
    List<StockVO> selectStockList(@Param("keyword") String keyword,
                                  @Param("warehouseId") Long warehouseId,
                                  @Param("onlyWarning") Boolean onlyWarning);
}
