package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.entity.SysLoginLog;
import com.fixflow.entity.SysOperationLog;

public interface SysLogService {
    PageResult<SysLoginLog> loginLogs(long current, long size, String username, Integer success);

    PageResult<SysOperationLog> operationLogs(long current, long size, String keyword, String module);
}
