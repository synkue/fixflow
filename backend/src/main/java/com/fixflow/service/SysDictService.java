package com.fixflow.service;

import com.fixflow.dto.MaterialCategoryDTO;
import com.fixflow.entity.SysDictData;
import com.fixflow.entity.SysDictType;

import java.util.List;
import java.util.Map;

public interface SysDictService {
    List<Map<String, Object>> listTypes();

    List<SysDictData> listData(String dictType);

    List<Map<String, Object>> allData();

    Long createType(SysDictType type);

    void updateType(Long id, SysDictType type);

    void deleteType(Long id);

    Long createData(SysDictData data);

    void updateData(Long id, SysDictData data);

    void deleteData(Long id);
}
