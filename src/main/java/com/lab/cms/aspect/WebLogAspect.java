package com.lab.cms.aspect;

import com.lab.cms.common.Result;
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

/**
 * 请求日志：方法、路径、结果码、耗时；不记录请求体，避免密码泄露。
 */
@Aspect
@Component
@Order(30)
public class WebLogAspect {
    private static final Logger LOGGER = LoggerFactory.getLogger(WebLogAspect.class);

    @Around("execution(* com.lab.cms.controller..*(..))")
    public Object logRequest(ProceedingJoinPoint joinPoint) throws Throwable {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes == null ? null : attributes.getRequest();
        String method = request == null ? "UNKNOWN" : request.getMethod();
        String path = request == null ? joinPoint.getSignature().toShortString() : request.getRequestURI();
        long start = System.currentTimeMillis();
        LOGGER.info("[REQ] {} {}", method, path);
        try {
            Object result = joinPoint.proceed();
            String code = result instanceof Result ? String.valueOf(((Result<?>) result).getCode()) : "n/a";
            LOGGER.info("[RESP] {} {} code={} elapsed={}ms", method, path, code,
                    System.currentTimeMillis() - start);
            return result;
        } catch (Throwable throwable) {
            LOGGER.warn("[ERR] {} {} type={} elapsed={}ms", method, path,
                    throwable.getClass().getSimpleName(), System.currentTimeMillis() - start);
            throw throwable;
        }
    }
}
