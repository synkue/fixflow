package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.entity.SysDictData;
import com.fixflow.entity.SysDictType;
import com.fixflow.mapper.SysDictDataMapper;
import com.fixflow.mapper.SysDictTypeMapper;
import com.fixflow.service.SysDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SysDictServiceImpl implements SysDictService {
    private final SysDictTypeMapper typeMapper;
    private final SysDictDataMapper dataMapper;

    @Override
    public List<Map<String, Object>> listTypes() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysDictType t : typeMapper.selectList(new LambdaQueryWrapper<SysDictType>().orderByAsc(SysDictType::getId))) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", t.getId());
            map.put("dictType", t.getDictType());
            map.put("dictName", t.getDictName());
            map.put("remark", t.getRemark());
            map.put("status", t.getStatus());
            map.put("createdAt", t.getCreatedAt());
            result.add(map);
        }
        return result;
    }

    @Override
    public List<SysDictData> listData(String dictType) {
        return dataMapper.selectList(new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, dictType).eq(SysDictData::getStatus, 1)
                .orderByAsc(SysDictData::getSort, SysDictData::getId));
    }

    @Override
    public List<Map<String, Object>> allData() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysDictType t : typeMapper.selectList(new LambdaQueryWrapper<SysDictType>()
                .eq(SysDictType::getStatus, 1).orderByAsc(SysDictType::getId))) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("dictType", t.getDictType());
            map.put("dictName", t.getDictName());
            map.put("items", listData(t.getDictType()));
            result.add(map);
        }
        return result;
    }

    @Override
    public Long createType(SysDictType type) {
        if (type.getDictType() == null || type.getDictType().isBlank()) {
            throw new BizException(400, "字典类型不能为空");
        }
        Long exists = typeMapper.selectCount(new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getDictType, type.getDictType()));
        if (exists != null && exists > 0) {
            throw BizException.conflict("字典类型已存在");
        }
        type.setId(null);
        if (type.getStatus() == null) {
            type.setStatus(1);
        }
        typeMapper.insert(type);
        return type.getId();
    }

    @Override
    public void updateType(Long id, SysDictType type) {
        SysDictType db = typeMapper.selectById(id);
        if (db == null) {
            throw BizException.notFound("字典类型不存在");
        }
        db.setDictName(type.getDictName());
        db.setRemark(type.getRemark());
        if (type.getStatus() != null) {
            db.setStatus(type.getStatus());
        }
        typeMapper.updateById(db);
    }

    @Override
    @Transactional
    public void deleteType(Long id) {
        SysDictType db = typeMapper.selectById(id);
        if (db == null) {
            throw BizException.notFound("字典类型不存在");
        }
        dataMapper.delete(new LambdaQueryWrapper<SysDictData>().eq(SysDictData::getDictType, db.getDictType()));
        typeMapper.deleteById(id);
    }

    @Override
    public Long createData(SysDictData data) {
        if (data.getDictType() == null || data.getLabel() == null || data.getValue() == null) {
            throw new BizException(400, "字典项参数不完整");
        }
        data.setId(null);
        if (data.getStatus() == null) {
            data.setStatus(1);
        }
        if (data.getSort() == null) {
            data.setSort(0);
        }
        dataMapper.insert(data);
        return data.getId();
    }

    @Override
    public void updateData(Long id, SysDictData data) {
        SysDictData db = dataMapper.selectById(id);
        if (db == null) {
            throw BizException.notFound("字典项不存在");
        }
        db.setLabel(data.getLabel());
        db.setValue(data.getValue());
        db.setColor(data.getColor());
        if (data.getSort() != null) {
            db.setSort(data.getSort());
        }
        if (data.getStatus() != null) {
            db.setStatus(data.getStatus());
        }
        dataMapper.updateById(db);
    }

    @Override
    public void deleteData(Long id) {
        if (dataMapper.deleteById(id) == 0) {
            throw BizException.notFound("字典项不存在");
        }
    }
}
