package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.PageResult;
import com.fixflow.entity.SysLoginLog;
import com.fixflow.entity.SysOperationLog;
import com.fixflow.mapper.SysLoginLogMapper;
import com.fixflow.mapper.SysOperationLogMapper;
import com.fixflow.service.SysLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SysLogServiceImpl implements SysLogService {
    private final SysLoginLogMapper loginLogMapper;
    private final SysOperationLogMapper operationLogMapper;

    @Override
    public PageResult<SysLoginLog> loginLogs(long current, long size, String username, Integer success) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<SysLoginLog>().orderByDesc(SysLoginLog::getCreatedAt);
        if (username != null && !username.isBlank()) {
            wrapper.like(SysLoginLog::getUsername, username);
        }
        if (success != null) {
            wrapper.eq(SysLoginLog::getSuccess, success);
        }
        Page<SysLoginLog> page = loginLogMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResult<SysOperationLog> operationLogs(long current, long size, String keyword, String module) {
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<SysOperationLog>()
                .orderByDesc(SysOperationLog::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SysOperationLog::getUsername, keyword).or().like(SysOperationLog::getAction, keyword));
        }
        if (module != null && !module.isBlank()) {
            wrapper.eq(SysOperationLog::getModule, module);
        }
        Page<SysOperationLog> page = operationLogMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
