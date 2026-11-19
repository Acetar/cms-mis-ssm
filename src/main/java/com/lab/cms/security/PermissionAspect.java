package com.lab.cms.security;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 接口级权限校验：只回答“有没有这个功能权限”，数据归属由 Service 再校验。
 */
@Aspect
@Component
@Order(20)
public class PermissionAspect {

    @Around("@annotation(required)")
    public Object check(ProceedingJoinPoint joinPoint, RequirePermission required) throws Throwable {
        LoginUser user = LoginUserHolder.get();
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!user.hasPermission(required.value())) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "权限不足：" + required.value());
        }
        return joinPoint.proceed();
    }
}
