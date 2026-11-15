package com.lab.cms.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.cms.entity.SysOperationLog;
import com.lab.cms.security.LoginUser;
import com.lab.cms.security.LoginUserHolder;
import com.lab.cms.service.OperationLogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志切面：记录谁在什么时候对哪个模块做了什么，结果与耗时。
 * 日志使用 REQUIRES_NEW 独立事务，主事务回滚不影响失败日志落库。
 */
@Aspect
@Component
@Order(10)
public class OperationLogAspect {
    private static final Logger LOGGER = LoggerFactory.getLogger(OperationLogAspect.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final OperationLogService operationLogService;

    public OperationLogAspect(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @Around("@annotation(logOperation)")
    public Object around(ProceedingJoinPoint joinPoint, LogOperation logOperation) throws Throwable {
        long start = System.currentTimeMillis();
        int status = 1;
        String error = null;
        Object result = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable throwable) {
            status = 0;
            error = throwable.getMessage();
            throw throwable;
        } finally {
            try {
                SysOperationLog log = buildLog(joinPoint, logOperation, status, error,
                        (int) (System.currentTimeMillis() - start));
                operationLogService.save(log);
            } catch (Exception ex) {
                LOGGER.warn("操作日志写入失败", ex);
            }
        }
    }

    private SysOperationLog buildLog(ProceedingJoinPoint joinPoint, LogOperation annotation,
                                     int status, String error, int duration) {
        SysOperationLog log = new SysOperationLog();
        LoginUser user = LoginUserHolder.get();
        if (user != null) {
            log.setUserId(user.getUserId());
            log.setUsername(user.getUsername());
        }
        log.setModule(annotation.module());
        log.setOperation(annotation.operation());
        log.setPermCode(annotation.permCode());
        log.setStatus(status);
        log.setErrorMsg(truncate(error, 1000));
        log.setDurationMs(duration);
        log.setCreateTime(LocalDateTime.now());

        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            log.setRequestMethod(request.getMethod());
            log.setRequestUri(truncate(request.getRequestURI(), 255));
            log.setIp(truncate(clientIp(request), 45));
            log.setUserAgent(truncate(request.getHeader("User-Agent"), 500));
        }
        log.setRequestParams(truncate(sanitize(args(joinPoint.getArgs())), 2000));
        return log;
    }

    private String args(Object[] args) {
        List<Object> values = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null || arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
                continue;
            }
            String name = arg.getClass().getName();
            if (name.startsWith("org.springframework.validation")
                    || name.startsWith("org.springframework.web.multipart")) {
                continue;
            }
            values.add(arg);
        }
        try {
            return MAPPER.writeValueAsString(values);
        } catch (Exception ex) {
            return String.valueOf(values);
        }
    }

    private String sanitize(String value) {
        if (value == null) {
            return null;
        }
        return value.replaceAll("(?i)(\"?(?:password|token|authorization)\"?\\s*[:=]\\s*\")([^\"]*)(\")",
                "$1******$3");
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
