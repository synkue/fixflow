package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.*;
import com.fixflow.entity.InvMaterial;
import com.fixflow.entity.InvMaterialCategory;
import com.fixflow.entity.InvStockLog;
import com.fixflow.entity.InvSupplier;
import com.fixflow.entity.InvWarehouse;
import com.fixflow.service.InventoryService;
import com.fixflow.vo.StockVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventoryService;

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/stocks")
    public Result<List<StockVO>> stocks(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long warehouseId,
                                        @RequestParam(required = false) Boolean onlyWarning) {
        return Result.ok(inventoryService.stocks(keyword, warehouseId, onlyWarning));
    }

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/stocks/warnings")
    public Result<List<StockVO>> warnings() {
        return Result.ok(inventoryService.warnings());
    }

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/warehouses")
    public Result<List<InvWarehouse>> warehouses() {
        return Result.ok(inventoryService.warehouses());
    }

    @PreAuthorize("hasAnyAuthority('inv:stock:in','inv:material:manage')")
    @OperationLog(module = "配件库存", action = "保存仓库")
    @PostMapping("/warehouses")
    public Result<Map<String, Object>> saveWarehouse(@RequestParam(required = false) Long id,
                                                     @Valid @RequestBody WarehouseDTO dto) {
        return Result.ok(Map.of("id", inventoryService.saveWarehouse(id, dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/suppliers")
    public Result<List<InvSupplier>> suppliers() {
        return Result.ok(inventoryService.suppliers());
    }

    @PreAuthorize("hasAnyAuthority('inv:stock:in','inv:material:manage')")
    @OperationLog(module = "配件库存", action = "保存供应商")
    @PostMapping("/suppliers")
    public Result<Map<String, Object>> saveSupplier(@RequestParam(required = false) Long id,
                                                    @Valid @RequestBody SupplierDTO dto) {
        return Result.ok(Map.of("id", inventoryService.saveSupplier(id, dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/material-categories")
    public Result<List<InvMaterialCategory>> materialCategories() {
        return Result.ok(inventoryService.materialCategories());
    }

    @PreAuthorize("hasAuthority('inv:material:manage')")
    @OperationLog(module = "配件库存", action = "新增配件分类")
    @PostMapping("/material-categories")
    public Result<Map<String, Object>> saveMaterialCategory(@Valid @RequestBody MaterialCategoryDTO dto) {
        return Result.ok(Map.of("id", inventoryService.saveMaterialCategory(dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/materials")
    public Result<PageResult<InvMaterial>> materials(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) Long categoryId) {
        return Result.ok(inventoryService.materials(current, size, keyword, categoryId));
    }

    @PreAuthorize("hasAuthority('inv:material:manage')")
    @OperationLog(module = "配件库存", action = "新增配件")
    @PostMapping("/materials")
    public Result<Map<String, Object>> createMaterial(@Valid @RequestBody MaterialDTO dto) {
        return Result.ok(Map.of("id", inventoryService.createMaterial(dto)));
    }

    @PreAuthorize("hasAuthority('inv:material:manage')")
    @OperationLog(module = "配件库存", action = "编辑配件")
    @PutMapping("/materials/{id}")
    public Result<Void> updateMaterial(@PathVariable Long id, @Valid @RequestBody MaterialDTO dto) {
        inventoryService.updateMaterial(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('inv:material:manage')")
    @OperationLog(module = "配件库存", action = "删除配件")
    @DeleteMapping("/materials/{id}")
    public Result<Void> deleteMaterial(@PathVariable Long id) {
        inventoryService.deleteMaterial(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('inv:stock:in')")
    @OperationLog(module = "配件库存", action = "入库")
    @PostMapping("/stock/in")
    public Result<Map<String, Object>> stockIn(@Valid @RequestBody StockInDTO dto) {
        return Result.ok(Map.of("logId", inventoryService.stockIn(dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:out')")
    @OperationLog(module = "配件库存", action = "出库/领料")
    @PostMapping("/stock/out")
    public Result<Map<String, Object>> stockOut(@Valid @RequestBody StockOutDTO dto) {
        return Result.ok(Map.of("logId", inventoryService.stockOut(dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:return')")
    @OperationLog(module = "配件库存", action = "退料")
    @PostMapping("/stock/return")
    public Result<Map<String, Object>> stockReturn(@Valid @RequestBody StockOutDTO dto) {
        return Result.ok(Map.of("logId", inventoryService.stockReturn(dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:damage')")
    @OperationLog(module = "配件库存", action = "报损")
    @PostMapping("/stock/damage")
    public Result<Map<String, Object>> stockDamage(@Valid @RequestBody StockOutDTO dto) {
        return Result.ok(Map.of("logId", inventoryService.stockDamage(dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:transfer')")
    @OperationLog(module = "配件库存", action = "库存调拨")
    @PostMapping("/stock/transfer")
    public Result<Void> stockTransfer(@Valid @RequestBody TransferDTO dto) {
        inventoryService.stockTransfer(dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('inv:stock:check')")
    @OperationLog(module = "配件库存", action = "库存盘点")
    @PostMapping("/stock/check")
    public Result<Map<String, Object>> stockCheck(@Valid @RequestBody StockCheckDTO dto) {
        return Result.ok(Map.of("logId", inventoryService.stockCheck(dto)));
    }

    @PreAuthorize("hasAuthority('inv:stock:list')")
    @GetMapping("/logs")
    public Result<PageResult<InvStockLog>> logs(@RequestParam(defaultValue = "1") long current,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) Long materialId,
                                                @RequestParam(required = false) Long warehouseId,
                                                @RequestParam(required = false) String type,
                                                @RequestParam(required = false) Long orderId) {
        return Result.ok(inventoryService.logs(current, size, materialId, warehouseId, type, orderId));
    }
}
