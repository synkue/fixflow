package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.CustomerDTO;
import com.fixflow.dto.FollowDTO;
import com.fixflow.dto.MergeDTO;
import com.fixflow.entity.CusCustomer;
import com.fixflow.entity.CusFollowRecord;

import java.util.List;
import java.util.Map;

public interface CustomerService {
    PageResult<CusCustomer> page(long current, long size, String keyword, String type, String level);

    Map<String, Object> detail(Long id);

    Long create(CustomerDTO dto);

    void update(Long id, CustomerDTO dto);

    void delete(Long id);

    List<CusCustomer> duplicates(String phone, String name);

    List<CusFollowRecord> follows(Long customerId);

    Long addFollow(Long customerId, FollowDTO dto);

    void merge(MergeDTO dto);

    Map<String, Object> importCsv(java.io.InputStream inputStream);

    String exportCsv(String keyword);

    List<Map<String, Object>> options();
}
