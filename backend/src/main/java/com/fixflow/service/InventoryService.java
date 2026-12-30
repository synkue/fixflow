package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.*;
import com.fixflow.entity.InvMaterial;
import com.fixflow.entity.InvMaterialCategory;
import com.fixflow.entity.InvStockLog;
import com.fixflow.entity.InvSupplier;
import com.fixflow.entity.InvWarehouse;
import com.fixflow.vo.StockVO;

import java.util.List;

public interface InventoryService {
    List<StockVO> stocks(String keyword, Long warehouseId, Boolean onlyWarning);

    List<StockVO> warnings();

    List<InvWarehouse> warehouses();

    Long saveWarehouse(Long id, WarehouseDTO dto);

    List<InvSupplier> suppliers();

    Long saveSupplier(Long id, SupplierDTO dto);

    List<InvMaterialCategory> materialCategories();

    Long saveMaterialCategory(MaterialCategoryDTO dto);

    PageResult<InvMaterial> materials(long current, long size, String keyword, Long categoryId);

    Long createMaterial(MaterialDTO dto);

    void updateMaterial(Long id, MaterialDTO dto);

    void deleteMaterial(Long id);

    Long stockIn(StockInDTO dto);

    Long stockOut(StockOutDTO dto);

    Long stockReturn(StockOutDTO dto);

    Long stockDamage(StockOutDTO dto);

    void stockTransfer(TransferDTO dto);

    Long stockCheck(StockCheckDTO dto);

    PageResult<InvStockLog> logs(long current, long size, Long materialId, Long warehouseId, String type, Long orderId);
}
