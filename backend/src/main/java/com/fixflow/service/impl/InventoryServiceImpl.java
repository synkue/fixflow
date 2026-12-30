package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.OrderStatus;
import com.fixflow.common.PageResult;
import com.fixflow.dto.*;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.InventoryService;
import com.fixflow.service.NotificationService;
import com.fixflow.tenant.TenantContext;
import com.fixflow.vo.StockVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {
    private final InvStockMapper stockMapper;
    private final InvStockLogMapper stockLogMapper;
    private final InvMaterialMapper materialMapper;
    private final InvMaterialCategoryMapper categoryMapper;
    private final InvWarehouseMapper warehouseMapper;
    private final InvSupplierMapper supplierMapper;
    private final InventoryQueryMapper inventoryQueryMapper;
    private final WkoOrderMapper orderMapper;
    private final NotificationService notificationService;

    @Override
    public List<StockVO> stocks(String keyword, Long warehouseId, Boolean onlyWarning) {
        return inventoryQueryMapper.selectStockList(keyword, warehouseId, onlyWarning);
    }

    @Override
    public List<StockVO> warnings() {
        return inventoryQueryMapper.selectStockList(null, null, true);
    }

    // ------------------------- 基础档案 -------------------------

    @Override
    public List<InvWarehouse> warehouses() {
        return warehouseMapper.selectList(new LambdaQueryWrapper<InvWarehouse>().orderByAsc(InvWarehouse::getId));
    }

    @Override
    public Long saveWarehouse(Long id, WarehouseDTO dto) {
        if (id == null) {
            Long exists = warehouseMapper.selectCount(new LambdaQueryWrapper<InvWarehouse>()
                    .eq(InvWarehouse::getCode, dto.code().trim()));
            if (exists != null && exists > 0) {
                throw BizException.conflict("仓库编码已存在");
            }
            InvWarehouse w = new InvWarehouse();
            w.setName(dto.name());
            w.setCode(dto.code().trim().toUpperCase());
            w.setAddress(dto.address());
            w.setContact(dto.contact());
            w.setStatus(1);
            warehouseMapper.insert(w);
            return w.getId();
        }
        InvWarehouse w = warehouseMapper.selectById(id);
        if (w == null) {
            throw BizException.notFound("仓库不存在");
        }
        w.setName(dto.name());
        w.setAddress(dto.address());
        w.setContact(dto.contact());
        warehouseMapper.updateById(w);
        return id;
    }

    @Override
    public List<InvSupplier> suppliers() {
        return supplierMapper.selectList(new LambdaQueryWrapper<InvSupplier>().orderByAsc(InvSupplier::getId));
    }

    @Override
    public Long saveSupplier(Long id, SupplierDTO dto) {
        if (id == null) {
            InvSupplier s = new InvSupplier();
            s.setName(dto.name());
            s.setContact(dto.contact());
            s.setPhone(dto.phone());
            s.setAddress(dto.address());
            s.setStatus(1);
            supplierMapper.insert(s);
            return s.getId();
        }
        InvSupplier s = supplierMapper.selectById(id);
        if (s == null) {
            throw BizException.notFound("供应商不存在");
        }
        s.setName(dto.name());
        s.setContact(dto.contact());
        s.setPhone(dto.phone());
        s.setAddress(dto.address());
        supplierMapper.updateById(s);
        return id;
    }

    @Override
    public List<InvMaterialCategory> materialCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<InvMaterialCategory>()
                .orderByAsc(InvMaterialCategory::getSort, InvMaterialCategory::getId));
    }

    @Override
    public Long saveMaterialCategory(MaterialCategoryDTO dto) {
        InvMaterialCategory c = new InvMaterialCategory();
        c.setName(dto.name());
        c.setParentId(0L);
        c.setSort(dto.sort() == null ? 0 : dto.sort());
        categoryMapper.insert(c);
        return c.getId();
    }

    @Override
    public PageResult<InvMaterial> materials(long current, long size, String keyword, Long categoryId) {
        LambdaQueryWrapper<InvMaterial> wrapper = new LambdaQueryWrapper<InvMaterial>().orderByAsc(InvMaterial::getMaterialNo);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(InvMaterial::getName, keyword).or().like(InvMaterial::getMaterialNo, keyword)
                    .or().like(InvMaterial::getModel, keyword).or().like(InvMaterial::getBrand, keyword));
        }
        if (categoryId != null) {
            wrapper.eq(InvMaterial::getCategoryId, categoryId);
        }
        Page<InvMaterial> page = materialMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Long createMaterial(MaterialDTO dto) {
        Long exists = materialMapper.selectCount(new LambdaQueryWrapper<InvMaterial>()
                .eq(InvMaterial::getMaterialNo, dto.materialNo().trim()));
        if (exists != null && exists > 0) {
            throw BizException.conflict("配件编号已存在");
        }
        validateMaterialRefs(dto);
        InvMaterial m = new InvMaterial();
        applyMaterial(m, dto);
        m.setStatus(dto.status() == null ? 1 : dto.status());
        materialMapper.insert(m);
        return m.getId();
    }

    private void validateMaterialRefs(MaterialDTO dto) {
        if (dto.categoryId() != null && categoryMapper.selectById(dto.categoryId()) == null) {
            throw new BizException(400, "配件分类不存在");
        }
        if (dto.supplierId() != null && supplierMapper.selectById(dto.supplierId()) == null) {
            throw new BizException(400, "供应商不存在");
        }
        if (dto.purchasePrice() != null && dto.purchasePrice().signum() < 0) {
            throw new BizException(400, "采购成本不能为负数");
        }
        if (dto.salePrice() != null && dto.salePrice().signum() < 0) {
            throw new BizException(400, "销售价格不能为负数");
        }
    }

    private void applyMaterial(InvMaterial m, MaterialDTO dto) {
        m.setMaterialNo(dto.materialNo().trim());
        m.setName(dto.name().trim());
        m.setCategoryId(dto.categoryId());
        m.setBrand(dto.brand());
        m.setModel(dto.model());
        m.setSpec(dto.spec());
        m.setUnit(dto.unit() == null || dto.unit().isBlank() ? "个" : dto.unit());
        m.setPurchasePrice(dto.purchasePrice() == null ? BigDecimal.ZERO : dto.purchasePrice());
        m.setSalePrice(dto.salePrice() == null ? BigDecimal.ZERO : dto.salePrice());
        m.setSafetyStock(dto.safetyStock());
        m.setSupplierId(dto.supplierId());
    }

    @Override
    public void updateMaterial(Long id, MaterialDTO dto) {
        InvMaterial m = materialMapper.selectById(id);
        if (m == null) {
            throw BizException.notFound("配件不存在");
        }
        if (!m.getMaterialNo().equals(dto.materialNo().trim())) {
            Long exists = materialMapper.selectCount(new LambdaQueryWrapper<InvMaterial>()
                    .eq(InvMaterial::getMaterialNo, dto.materialNo().trim()).ne(InvMaterial::getId, id));
            if (exists != null && exists > 0) {
                throw BizException.conflict("配件编号已存在");
            }
        }
        validateMaterialRefs(dto);
        applyMaterial(m, dto);
        if (dto.status() != null) {
            m.setStatus(dto.status());
        }
        materialMapper.updateById(m);
    }

    @Override
    public void deleteMaterial(Long id) {
        if (materialMapper.deleteById(id) == 0) {
            throw BizException.notFound("配件不存在");
        }
    }

    // ------------------------- 库存操作 -------------------------

    private InvMaterial requireMaterial(Long materialId) {
        InvMaterial material = materialMapper.selectById(materialId);
        if (material == null) {
            throw new BizException(400, "配件不存在");
        }
        return material;
    }

    private InvWarehouse requireWarehouse(Long warehouseId) {
        InvWarehouse warehouse = warehouseMapper.selectById(warehouseId);
        if (warehouse == null) {
            throw new BizException(400, "仓库不存在");
        }
        return warehouse;
    }

    /** 在当前事务内锁定库存行（不存在则先建 0 库存行），返回锁定后的最新库存。 */
    private InvStock lockStock(InvMaterial material, Long warehouseId, String location) {
        requireWarehouse(warehouseId);
        stockMapper.insertIfAbsent(TenantContext.requireTenantId(), material.getId(), warehouseId, location);
        InvStock stock = stockMapper.selectForUpdate(material.getId(), warehouseId);
        if (stock == null) {
            throw new BizException(500, "库存记录锁定失败，请重试");
        }
        return stock;
    }

    private Long writeLog(InvMaterial material, Long warehouseId, String type, int quantity, int before, int after,
                          BigDecimal unitCost, Long orderId, String refNo, String remark) {
        InvStockLog log = new InvStockLog();
        log.setMaterialId(material.getId());
        log.setWarehouseId(warehouseId);
        log.setType(type);
        log.setQuantity(quantity);
        log.setBeforeQty(before);
        log.setAfterQty(after);
        log.setUnitCost(unitCost == null ? material.getPurchasePrice() : unitCost);
        log.setOrderId(orderId);
        log.setRefNo(refNo);
        log.setRemark(remark);
        log.setOperatorId(SecurityUtils.currentOrNull() == null ? null : SecurityUtils.userId());
        stockLogMapper.insert(log);
        return log.getId();
    }

    private void checkWarning(InvMaterial material, int after) {
        if (material.getSafetyStock() != null && after <= material.getSafetyStock()) {
            notificationService.sendToRoles(List.of("WAREHOUSE", "ADMIN", "BOSS"),
                    "库存预警：" + material.getName(),
                    "配件 " + material.getName() + "（" + material.getMaterialNo() + "）当前库存 " + after
                            + "，低于安全库存 " + material.getSafetyStock(), "STOCK", "MATERIAL", material.getId());
        }
    }

    private WkoOrder requireActiveOrder(Long orderId) {
        if (orderId == null) {
            throw new BizException(400, "工单领料/退料必须关联工单");
        }
        WkoOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(400, "关联工单不存在");
        }
        if (OrderStatus.isTerminal(order.getStatus())) {
            throw new BizException(400, "已结束的工单不允许领料或退料");
        }
        return order;
    }

    @Override
    @Transactional
    public Long stockIn(StockInDTO dto) {
        InvMaterial material = requireMaterial(dto.materialId());
        InvStock stock = lockStock(material, dto.warehouseId(), null);
        int before = stock.getQuantity();
        int after = before + dto.quantity();
        stockMapper.updateQuantity(stock.getId(), after);
        return writeLog(material, dto.warehouseId(), "IN", dto.quantity(), before, after,
                dto.unitCost(), null, dto.refNo(), dto.remark());
    }

    private Long deduct(InvMaterial material, Long warehouseId, int quantity, String type, Long orderId,
                        String refNo, String remark) {
        InvStock stock = lockStock(material, warehouseId, null);
        int before = stock.getQuantity();
        if (before < quantity) {
            throw new BizException(400, "库存不足：【" + material.getName() + "】当前库存 " + before + "，需要 " + quantity);
        }
        int after = before - quantity;
        stockMapper.updateQuantity(stock.getId(), after);
        Long logId = writeLog(material, warehouseId, type, quantity, before, after, null, orderId, refNo, remark);
        checkWarning(material, after);
        return logId;
    }

    @Override
    @Transactional
    public Long stockOut(StockOutDTO dto) {
        InvMaterial material = requireMaterial(dto.materialId());
        requireActiveOrder(dto.orderId());
        return deduct(material, dto.warehouseId(), dto.quantity(), "OUT", dto.orderId(), dto.refNo(), dto.remark());
    }

    @Override
    @Transactional
    public Long stockReturn(StockOutDTO dto) {
        InvMaterial material = requireMaterial(dto.materialId());
        requireActiveOrder(dto.orderId());
        InvStock stock = lockStock(material, dto.warehouseId(), null);
        int before = stock.getQuantity();
        int after = before + dto.quantity();
        stockMapper.updateQuantity(stock.getId(), after);
        return writeLog(material, dto.warehouseId(), "RETURN", dto.quantity(), before, after, null,
                dto.orderId(), dto.refNo(), dto.remark());
    }

    @Override
    @Transactional
    public Long stockDamage(StockOutDTO dto) {
        InvMaterial material = requireMaterial(dto.materialId());
        if (dto.orderId() != null) {
            requireActiveOrder(dto.orderId());
        }
        return deduct(material, dto.warehouseId(), dto.quantity(), "DAMAGE", dto.orderId(), dto.refNo(), dto.remark());
    }

    @Override
    @Transactional
    public void stockTransfer(TransferDTO dto) {
        if (dto.fromWarehouseId().equals(dto.toWarehouseId())) {
            throw new BizException(400, "调出仓库与调入仓库不能相同");
        }
        InvMaterial material = requireMaterial(dto.materialId());
        requireWarehouse(dto.toWarehouseId());
        InvStock from = lockStock(material, dto.fromWarehouseId(), null);
        int beforeFrom = from.getQuantity();
        if (beforeFrom < dto.quantity()) {
            throw new BizException(400, "库存不足：【" + material.getName() + "】当前库存 " + beforeFrom + "，需要 " + dto.quantity());
        }
        int afterFrom = beforeFrom - dto.quantity();
        stockMapper.updateQuantity(from.getId(), afterFrom);
        writeLog(material, dto.fromWarehouseId(), "TRANSFER_OUT", dto.quantity(), beforeFrom, afterFrom, null, null, null, dto.remark());
        InvStock to = lockStock(material, dto.toWarehouseId(), null);
        int beforeTo = to.getQuantity();
        int afterTo = beforeTo + dto.quantity();
        stockMapper.updateQuantity(to.getId(), afterTo);
        writeLog(material, dto.toWarehouseId(), "TRANSFER_IN", dto.quantity(), beforeTo, afterTo, null, null, null, dto.remark());
        checkWarning(material, afterFrom);
    }

    @Override
    @Transactional
    public Long stockCheck(StockCheckDTO dto) {
        InvMaterial material = requireMaterial(dto.materialId());
        InvStock stock = lockStock(material, dto.warehouseId(), null);
        int before = stock.getQuantity();
        int after = dto.actualQuantity();
        if (before == after) {
            return writeLog(material, dto.warehouseId(), "CHECK", 0, before, after, null, null, null, dto.remark());
        }
        stockMapper.updateQuantity(stock.getId(), after);
        Long logId = writeLog(material, dto.warehouseId(), "CHECK", after - before, before, after, null, null, null, dto.remark());
        checkWarning(material, after);
        return logId;
    }

    @Override
    public PageResult<InvStockLog> logs(long current, long size, Long materialId, Long warehouseId, String type, Long orderId) {
        LambdaQueryWrapper<InvStockLog> wrapper = new LambdaQueryWrapper<InvStockLog>().orderByDesc(InvStockLog::getCreatedAt);
        if (materialId != null) {
            wrapper.eq(InvStockLog::getMaterialId, materialId);
        }
        if (warehouseId != null) {
            wrapper.eq(InvStockLog::getWarehouseId, warehouseId);
        }
        if (type != null && !type.isBlank()) {
            wrapper.eq(InvStockLog::getType, type);
        }
        if (orderId != null) {
            wrapper.eq(InvStockLog::getOrderId, orderId);
        }
        Page<InvStockLog> page = stockLogMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
