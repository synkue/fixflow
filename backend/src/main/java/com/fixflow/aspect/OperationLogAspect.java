package com.fixflow.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixflow.annotation.OperationLog;
import com.fixflow.entity.SysOperationLog;
import com.fixflow.mapper.SysOperationLogMapper;
import com.fixflow.security.LoginUser;
import com.fixflow.security.SecurityUtils;
import com.fixflow.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.OffsetDateTime;
import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {
    private final SysOperationLogMapper operationLogMapper;
    private final ObjectMapper objectMapper;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint pjp, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = true;
        String errorMsg = null;
        Object result = null;
        try {
            result = pjp.proceed();
            return result;
        } catch (Throwable t) {
            success = false;
            errorMsg = t.getMessage();
            throw t;
        } finally {
            try {
                save(pjp, operationLog, success, errorMsg, System.currentTimeMillis() - start);
            } catch (Exception e) {
                log.warn("记录操作日志失败: {}", e.getMessage());
            }
        }
    }

    private void save(ProceedingJoinPoint pjp, OperationLog op, boolean success, String errorMsg, long duration) {
        SysOperationLog entity = new SysOperationLog();
        LoginUser user = SecurityUtils.currentOrNull();
        if (user != null) {
            entity.setUserId(user.getUserId());
            entity.setUsername(user.getUsername());
            entity.setTenantId(user.getTenantId());
        } else if (TenantContext.get() != null) {
            entity.setTenantId(TenantContext.get());
        }
        entity.setModule(op.module());
        entity.setAction(op.action());
        entity.setMethod(pjp.getSignature().toShortString());
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            entity.setRequestUri(request.getRequestURI());
            entity.setRequestMethod(request.getMethod());
            entity.setIp(clientIp(request));
        }
        try {
            Object[] args = Arrays.stream(pjp.getArgs())
                    .filter(a -> !(a instanceof HttpServletRequest) && !(a instanceof jakarta.servlet.http.HttpServletResponse)
                            && !(a instanceof org.springframework.web.multipart.MultipartFile))
                    .toArray();
            String json = objectMapper.writeValueAsString(args);
            json = json.replaceAll("(\"(?:password|oldPassword|newPassword|apiKey|secret)\"\\s*:\\s*\")[^\"]*(\")", "$1***$2");
            entity.setParams(json.length() > 2000 ? json.substring(0, 2000) : json);
        } catch (Exception e) {
            entity.setParams("[unserializable]");
        }
        entity.setSuccess(success ? 1 : 0);
        entity.setErrorMsg(errorMsg == null ? null : (errorMsg.length() > 900 ? errorMsg.substring(0, 900) : errorMsg));
        entity.setDurationMs((int) duration);
        entity.setCreatedAt(OffsetDateTime.now());
        operationLogMapper.insert(entity);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
