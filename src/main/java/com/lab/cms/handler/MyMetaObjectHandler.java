package com.lab.cms.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.lab.cms.security.LoginUserHolder;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 审计字段自动填充：createTime/updateTime/createdBy/updateBy。
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        if (metaObject.hasSetter("createTime")) {
            setFieldValByName("createTime", now, metaObject);
        }
        if (metaObject.hasSetter("updateTime")) {
            setFieldValByName("updateTime", now, metaObject);
        }
        Long userId = LoginUserHolder.getUserId();
        if (userId != null && metaObject.hasSetter("createdBy")) {
            setFieldValByName("createdBy", userId, metaObject);
        }
        if (userId != null && metaObject.hasSetter("updateBy")) {
            setFieldValByName("updateBy", userId, metaObject);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.hasSetter("updateTime")) {
            setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        }
        Long userId = LoginUserHolder.getUserId();
        if (userId != null && metaObject.hasSetter("updateBy")) {
            setFieldValByName("updateBy", userId, metaObject);
        }
    }
}
