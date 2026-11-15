-- =====================================================================
-- 《JAVA框架技术（一）》课程设计 · 企业级 CMS 内容管理系统
-- 数据库初始化脚本（MySQL 8.0+）
-- 数据库：cms_db    字符集：utf8mb4    存储引擎：InnoDB
--
-- 说明：
--   1. 本脚本用于课程设计开发与演示环境，会删除并重建 cms_db 中的业务表；
--      请勿在存有真实数据的数据库中直接执行。
--   2. 六张核心表：sys_user、sys_role、sys_permission、cms_category、
--      cms_article、sys_operation_log；另有两张多对多关联表：
--      sys_user_role、sys_role_permission。
--   3. 所有业务表均使用 deleted 逻辑删除；文章使用 version 乐观锁。
--   4. 初始化账号（仅课程演示，首次登录后请修改）：
--        admin   / Admin@123456   超级管理员
--        editor  / Cms@123456     内容编辑
--        auditor / Cms@123456     审核员
--        author  / Cms@123456     作者
--      密码以 BCrypt 哈希存储，脚本中的哈希由 BCrypt(cost=10) 生成。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS cms_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE cms_db;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS sys_operation_log;
DROP TABLE IF EXISTS cms_article;
DROP TABLE IF EXISTS cms_category;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 1. 用户表：登录主体，一个用户可拥有多个角色
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
    user_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    username         VARCHAR(50)     NOT NULL                COMMENT '登录名，全局唯一',
    password         VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 密码哈希（含盐）',
    nickname         VARCHAR(50)     NOT NULL                COMMENT '显示昵称',
    email            VARCHAR(100)    DEFAULT NULL            COMMENT '邮箱',
    phone            VARCHAR(20)     DEFAULT NULL            COMMENT '手机号',
    avatar           VARCHAR(255)    DEFAULT NULL            COMMENT '头像 URL',
    status           TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 启用，0 禁用',
    last_login_time  DATETIME        DEFAULT NULL            COMMENT '最后登录时间',
    last_login_ip    VARCHAR(45)     DEFAULT NULL            COMMENT '最后登录 IP（兼容 IPv6）',
    created_by       BIGINT UNSIGNED DEFAULT NULL            COMMENT '创建人',
    update_by        BIGINT UNSIGNED DEFAULT NULL            COMMENT '最后修改人',
    create_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted          TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_status_deleted (status, deleted),
    CONSTRAINT chk_user_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_user_deleted CHECK (deleted IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统用户表';

-- ---------------------------------------------------------------------
-- 2. 角色表：角色的权限集合由 sys_role_permission 维护
-- ---------------------------------------------------------------------
CREATE TABLE sys_role (
    role_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色主键',
    role_code    VARCHAR(50)     NOT NULL                COMMENT '角色编码，全局唯一，如 SUPER_ADMIN',
    role_name    VARCHAR(50)     NOT NULL                COMMENT '角色名称',
    description  VARCHAR(200)    DEFAULT NULL            COMMENT '角色说明',
    sort         INT             NOT NULL DEFAULT 0      COMMENT '显示排序，越小越靠前',
    status       TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 启用，0 禁用',
    created_by   BIGINT UNSIGNED DEFAULT NULL            COMMENT '创建人',
    update_by    BIGINT UNSIGNED DEFAULT NULL            COMMENT '最后修改人',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_code (role_code),
    KEY idx_role_status_deleted (status, deleted),
    CONSTRAINT chk_role_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_role_deleted CHECK (deleted IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表';

-- ---------------------------------------------------------------------
-- 3. 权限表：树形结构，perm_code 与 @RequirePermission 注解一一对应
-- ---------------------------------------------------------------------
CREATE TABLE sys_permission (
    perm_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '权限主键',
    parent_id    BIGINT UNSIGNED DEFAULT NULL            COMMENT '父权限；NULL 表示根节点',
    perm_code    VARCHAR(100)    NOT NULL                COMMENT '权限编码，如 cms:article:audit',
    perm_name    VARCHAR(50)     NOT NULL                COMMENT '权限名称',
    perm_type    TINYINT         NOT NULL DEFAULT 2      COMMENT '类型：1 菜单，2 按钮，3 接口',
    sort         INT             NOT NULL DEFAULT 0      COMMENT '同级排序',
    status       TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 启用，0 禁用',
    description  VARCHAR(200)    DEFAULT NULL            COMMENT '说明',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (perm_id),
    UNIQUE KEY uk_perm_code (perm_code),
    KEY idx_perm_parent (parent_id),
    KEY idx_perm_type_status (perm_type, status),
    CONSTRAINT fk_perm_parent FOREIGN KEY (parent_id) REFERENCES sys_permission (perm_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_perm_type CHECK (perm_type IN (1, 2, 3)),
    CONSTRAINT chk_perm_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_perm_deleted CHECK (deleted IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '权限表（菜单/按钮/接口）';

-- ---------------------------------------------------------------------
-- 4. 用户-角色关联表（多对多拆解）
-- ---------------------------------------------------------------------
CREATE TABLE sys_user_role (
    user_id     BIGINT UNSIGNED NOT NULL COMMENT '用户主键',
    role_id     BIGINT UNSIGNED NOT NULL COMMENT '角色主键',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (user_id, role_id),
    KEY idx_user_role_role (role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户-角色关联表';

-- ---------------------------------------------------------------------
-- 5. 角色-权限关联表（多对多拆解）
-- ---------------------------------------------------------------------
CREATE TABLE sys_role_permission (
    role_id     BIGINT UNSIGNED NOT NULL COMMENT '角色主键',
    perm_id     BIGINT UNSIGNED NOT NULL COMMENT '权限主键',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (role_id, perm_id),
    KEY idx_role_perm_perm (perm_id),
    CONSTRAINT fk_role_perm_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_role_perm_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (perm_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色-权限关联表';

-- ---------------------------------------------------------------------
-- 6. 内容分类表：parent_id 自关联形成多级树（建议最多 3 级）
-- ---------------------------------------------------------------------
CREATE TABLE cms_category (
    category_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分类主键',
    parent_id     BIGINT UNSIGNED DEFAULT NULL            COMMENT '父分类；NULL 表示一级分类',
    category_name VARCHAR(50)     NOT NULL                COMMENT '分类名称',
    category_code VARCHAR(50)     NOT NULL                COMMENT '分类编码，全局唯一',
    description   VARCHAR(200)    DEFAULT NULL            COMMENT '分类说明',
    level         TINYINT         NOT NULL DEFAULT 1      COMMENT '层级：1/2/3',
    sort          INT             NOT NULL DEFAULT 0      COMMENT '同级排序，越小越靠前',
    status        TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1 启用，0 停用',
    created_by    BIGINT UNSIGNED DEFAULT NULL            COMMENT '创建人',
    update_by     BIGINT UNSIGNED DEFAULT NULL            COMMENT '最后修改人',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (category_id),
    UNIQUE KEY uk_category_code (category_code),
    UNIQUE KEY uk_category_parent_name (parent_id, category_name),
    KEY idx_category_parent_sort (parent_id, sort),
    KEY idx_category_status (status, deleted),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES cms_category (category_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_category_level CHECK (level BETWEEN 1 AND 3),
    CONSTRAINT chk_category_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_category_deleted CHECK (deleted IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '内容分类表（多级树）';

-- ---------------------------------------------------------------------
-- 7. 文章表：核心业务表，status 形成发布审核状态机
--    0 草稿 / 1 待审核 / 2 已发布 / 3 已驳回 / 4 已下架
-- ---------------------------------------------------------------------
CREATE TABLE cms_article (
    article_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文章主键',
    title         VARCHAR(200)    NOT NULL                COMMENT '标题',
    summary       VARCHAR(500)    DEFAULT NULL            COMMENT '摘要',
    content       LONGTEXT        NOT NULL                COMMENT '正文（HTML）',
    cover_image   VARCHAR(500)    DEFAULT NULL            COMMENT '封面图 URL',
    category_id   BIGINT UNSIGNED NOT NULL                COMMENT '所属分类',
    author_id     BIGINT UNSIGNED NOT NULL                COMMENT '作者',
    status        TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0 草稿，1 待审核，2 已发布，3 已驳回，4 已下架',
    audit_user_id BIGINT UNSIGNED DEFAULT NULL            COMMENT '审核人',
    audit_time    DATETIME        DEFAULT NULL            COMMENT '审核时间',
    audit_remark  VARCHAR(500)    DEFAULT NULL            COMMENT '审核意见（驳回时必填）',
    publish_time  DATETIME        DEFAULT NULL            COMMENT '发布时间',
    offline_time  DATETIME        DEFAULT NULL            COMMENT '下架时间',
    view_count    INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '浏览量',
    is_top        TINYINT         NOT NULL DEFAULT 0      COMMENT '是否置顶：1 是，0 否',
    is_recommend  TINYINT         NOT NULL DEFAULT 0      COMMENT '是否推荐：1 是，0 否',
    sort          INT             NOT NULL DEFAULT 0      COMMENT '排序值',
    version       INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    created_by    BIGINT UNSIGNED DEFAULT NULL            COMMENT '创建人',
    update_by     BIGINT UNSIGNED DEFAULT NULL            COMMENT '最后修改人',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (article_id),
    KEY idx_article_category_status (category_id, status, publish_time),
    KEY idx_article_author_status (author_id, status),
    KEY idx_article_status_publish (status, publish_time),
    KEY idx_article_create_time (create_time),
    KEY idx_article_title (title(50)),
    FULLTEXT KEY ft_article_title_summary (title, summary) WITH PARSER ngram,
    CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES cms_category (category_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_article_author FOREIGN KEY (author_id) REFERENCES sys_user (user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_article_auditor FOREIGN KEY (audit_user_id) REFERENCES sys_user (user_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_article_status CHECK (status IN (0, 1, 2, 3, 4)),
    CONSTRAINT chk_article_top CHECK (is_top IN (0, 1)),
    CONSTRAINT chk_article_recommend CHECK (is_recommend IN (0, 1)),
    CONSTRAINT chk_article_deleted CHECK (deleted IN (0, 1)),
    CONSTRAINT chk_article_version CHECK (version >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章表';

-- ---------------------------------------------------------------------
-- 8. 操作日志表：记录写操作，保留操作人快照；不做逻辑删除
-- ---------------------------------------------------------------------
CREATE TABLE sys_operation_log (
    log_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志主键',
    user_id        BIGINT UNSIGNED DEFAULT NULL            COMMENT '操作人；用户删除后置空',
    username       VARCHAR(50)     DEFAULT NULL            COMMENT '操作人用户名快照',
    module         VARCHAR(50)     NOT NULL                COMMENT '业务模块，如 文章管理',
    operation      VARCHAR(100)    NOT NULL                COMMENT '操作名称，如 发布文章',
    perm_code      VARCHAR(100)    DEFAULT NULL            COMMENT '关联权限编码',
    request_method VARCHAR(10)     NOT NULL                COMMENT 'HTTP 方法',
    request_uri    VARCHAR(255)    NOT NULL                COMMENT '请求路径',
    request_params TEXT            DEFAULT NULL            COMMENT '请求参数（脱敏、截断）',
    ip             VARCHAR(45)     DEFAULT NULL            COMMENT '客户端 IP',
    user_agent     VARCHAR(500)    DEFAULT NULL            COMMENT '浏览器 UA',
    status         TINYINT         NOT NULL DEFAULT 1      COMMENT '结果：1 成功，0 失败',
    error_msg      VARCHAR(1000)   DEFAULT NULL            COMMENT '失败原因',
    duration_ms    INT UNSIGNED    DEFAULT NULL            COMMENT '耗时（毫秒）',
    create_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (log_id),
    KEY idx_log_user_time (user_id, create_time),
    KEY idx_log_create_time (create_time),
    KEY idx_log_module_time (module, create_time),
    KEY idx_log_status (status),
    CONSTRAINT fk_log_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_log_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志表';

-- =====================================================================
-- 初始化数据
-- =====================================================================

-- 用户（密码：admin=Admin@123456，其余=Cms@123456）
INSERT INTO sys_user
    (user_id, username, password, nickname, email, status, created_by, create_time)
VALUES
    (1, 'admin', '$2a$10$CARSo4Sg6herhE9DuoqOe./5Xlo7q91S/j4UmoOtCc1pFvnWdJB0O', '系统管理员', 'admin@cms.local', 1, 1, '2026-11-01 09:00:00'),
    (2, 'editor', '$2a$10$BZ7CI32GrbzucDYD/FK1GOilg0L/LQDbG7TfmbQbliSJlBSZxubBW', '内容编辑', 'editor@cms.local', 1, 1, '2026-11-01 09:10:00'),
    (3, 'auditor', '$2a$10$BZ7CI32GrbzucDYD/FK1GOilg0L/LQDbG7TfmbQbliSJlBSZxubBW', '审核员', 'auditor@cms.local', 1, 1, '2026-11-01 09:20:00'),
    (4, 'author', '$2a$10$BZ7CI32GrbzucDYD/FK1GOilg0L/LQDbG7TfmbQbliSJlBSZxubBW', '专栏作者', 'author@cms.local', 1, 1, '2026-11-01 09:30:00');

-- 角色
INSERT INTO sys_role (role_id, role_code, role_name, description, sort, status, created_by) VALUES
    (1, 'SUPER_ADMIN', '超级管理员', '拥有全部权限，可管理用户、角色、权限与所有内容', 1, 1, 1),
    (2, 'EDITOR', '内容编辑', '维护分类与文章，可创建、编辑、删除文章并提交审核', 2, 1, 1),
    (3, 'AUDITOR', '审核员', '审核文章、发布与下架，不参与用户权限管理', 3, 1, 1),
    (4, 'AUTHOR', '作者', '创建和编辑本人文章，提交审核，不能审核或发布', 4, 1, 1);

-- 权限：1-3 为菜单根节点，其余为按钮/接口权限
INSERT INTO sys_permission (perm_id, parent_id, perm_code, perm_name, perm_type, sort, status) VALUES
    (1,  NULL, 'system',                     '系统管理',       1, 10, 1),
    (2,  NULL, 'cms',                        '内容管理',       1, 20, 1),
    (3,  NULL, 'log',                        '日志审计',       1, 30, 1),

    (4,  1, 'system:user:view',              '查看用户',       2, 1,  1),
    (5,  1, 'system:user:create',            '新增用户',       2, 2,  1),
    (6,  1, 'system:user:update',            '修改用户',       2, 3,  1),
    (7,  1, 'system:user:delete',            '删除用户',       2, 4,  1),
    (8,  1, 'system:user:assign-role',       '分配角色',       2, 5,  1),
    (9,  1, 'system:role:view',              '查看角色',       2, 6,  1),
    (10, 1, 'system:role:create',            '新增角色',       2, 7,  1),
    (11, 1, 'system:role:update',            '修改角色',       2, 8,  1),
    (12, 1, 'system:role:delete',            '删除角色',       2, 9,  1),
    (13, 1, 'system:role:assign-permission', '分配权限',       2, 10, 1),

    (14, 2, 'cms:category:view',             '查看分类',       2, 1,  1),
    (15, 2, 'cms:category:create',           '新增分类',       2, 2,  1),
    (16, 2, 'cms:category:update',           '修改分类',       2, 3,  1),
    (17, 2, 'cms:category:delete',           '删除分类',       2, 4,  1),
    (18, 2, 'cms:article:view',              '查看文章',       2, 5,  1),
    (19, 2, 'cms:article:create',            '新增文章',       2, 6,  1),
    (20, 2, 'cms:article:update',            '修改文章',       2, 7,  1),
    (21, 2, 'cms:article:delete',            '删除文章',       2, 8,  1),
    (22, 2, 'cms:article:audit',             '审核文章',       2, 9,  1),
    (23, 2, 'cms:article:publish',           '发布/下架文章',  2, 10, 1),

    (24, 3, 'log:view',                      '查看操作日志',   2, 1,  1);

-- 用户-角色
INSERT INTO sys_user_role (user_id, role_id) VALUES
    (1, 1),
    (2, 2),
    (3, 3),
    (4, 4);

-- 角色-权限
-- 超级管理员：全部权限
INSERT INTO sys_role_permission (role_id, perm_id)
SELECT 1, perm_id FROM sys_permission WHERE deleted = 0;

-- 内容编辑
INSERT INTO sys_role_permission (role_id, perm_id) VALUES
    (2, 2), (2, 14), (2, 15), (2, 16), (2, 17),
    (2, 18), (2, 19), (2, 20), (2, 21);

-- 审核员
INSERT INTO sys_role_permission (role_id, perm_id) VALUES
    (3, 2), (3, 14), (3, 18), (3, 22), (3, 23);

-- 作者
INSERT INTO sys_role_permission (role_id, perm_id) VALUES
    (4, 2), (4, 14), (4, 18), (4, 19), (4, 20);

-- 分类（三级树示例）
INSERT INTO cms_category
    (category_id, parent_id, category_name, category_code, description, level, sort, status, created_by)
VALUES
    (1, NULL, '新闻中心', 'news',         '公司新闻与行业资讯', 1, 10, 1, 1),
    (2, 1,    '公司新闻', 'company-news', '公司动态、产品发布', 2, 1,  1, 1),
    (3, 1,    '行业动态', 'industry',     '行业趋势与政策解读', 2, 2,  1, 1),
    (4, NULL, '技术文档', 'tech',         '研发与技术分享',     1, 20, 1, 1),
    (5, 4,    'Java 技术', 'java',        'Java 与框架实践',    2, 1,  1, 1),
    (6, 4,    '数据库',    'database',    'MySQL 与持久层',     2, 2,  1, 1),
    (7, NULL, '产品中心', 'product',      '产品介绍与更新',     1, 30, 1, 1),
    (8, NULL, '帮助中心', 'help',         '使用帮助（暂停用）', 1, 40, 0, 1);

-- 文章（覆盖 5 种状态，便于演示状态机）
INSERT INTO cms_article
    (article_id, title, summary, content, cover_image, category_id, author_id, status,
     audit_user_id, audit_time, audit_remark, publish_time, offline_time,
     view_count, is_top, is_recommend, sort, created_by)
VALUES
    (1, 'CMS 内容管理平台正式上线',
     '平台完成分类、文章、审核与权限模块建设，正式进入试运行。',
     '<p>经过一个版本周期的开发，CMS 内容管理平台已完成核心功能建设……</p>',
     NULL, 2, 2, 2, 3, '2026-11-10 10:20:00', '内容完整，同意发布',
     '2026-11-10 10:30:00', NULL, 128, 1, 1, 100, 2),
    (2, '2026 年内容运营规划（待审核）',
     '围绕技术品牌建设，规划全年选题与发布节奏。',
     '<p>本年度内容运营将聚焦 Java 框架、数据库与工程实践……</p>',
     NULL, 2, 4, 1, NULL, NULL, NULL, NULL, NULL, 0, 0, 0, 90, 4),
    (3, 'Java 17 新特性在业务系统中的落地实践',
     '从密封类、Record 到虚拟线程，梳理升级收益与风险。',
     '<p>Java 17 是继 Java 8 之后的又一个 LTS 版本……</p>',
     NULL, 5, 2, 2, 3, '2026-11-12 15:00:00', '技术内容准确，同意发布',
     '2026-11-12 15:10:00', NULL, 356, 0, 1, 80, 2),
    (4, 'MyBatis-Plus 分页插件使用说明（已驳回）',
     '记录分页插件配置与常见失效场景。',
     '<p>分页插件需要在 SqlSessionFactory 中注册……</p>',
     NULL, 6, 4, 3, 3, '2026-11-13 09:40:00', '缺少版本兼容说明与示例，请补充后重新提交',
     NULL, NULL, 0, 0, 0, 70, 4),
    (5, '产品 V2.0 发布预告（草稿）',
     'V2.0 将带来全新的内容工作台与审核流。',
     '<p>产品 V2.0 正在内测，预计下月发布……</p>',
     NULL, 7, 4, 0, NULL, NULL, NULL, NULL, NULL, 0, 0, 0, 60, 4),
    (6, '旧版帮助中心使用说明（已下架）',
     '已由新版帮助中心替代。',
     '<p>本文档适用于旧版控制台……</p>',
     NULL, 8, 4, 4, 3, '2026-10-01 11:00:00', '内容已过期，先下架',
     '2026-10-01 11:10:00', '2026-11-01 09:00:00', 45, 0, 0, 50, 4);

-- 操作日志示例
INSERT INTO sys_operation_log
    (user_id, username, module, operation, perm_code, request_method, request_uri,
     request_params, ip, user_agent, status, duration_ms, create_time)
VALUES
    (1, 'admin',   '认证管理', '登录系统',   NULL,                 'POST', '/api/auth/login',   '{"username":"admin"}', '127.0.0.1', 'Mozilla/5.0', 1, 86,  '2026-11-15 09:00:00'),
    (3, 'auditor', '文章管理', '审核通过',   'cms:article:audit',  'PUT',  '/api/articles/3/audit', '{"approved":true}', '127.0.0.1', 'Mozilla/5.0', 1, 42,  '2026-11-15 10:20:00'),
    (2, 'editor',  '文章管理', '新增文章',   'cms:article:create', 'POST', '/api/articles',     '{"title":"..."}',    '127.0.0.1', 'Mozilla/5.0', 1, 58,  '2026-11-15 11:05:00'),
    (4, 'author',  '文章管理', '批量删除',   'cms:article:delete', 'DELETE', '/api/articles',   '{"ids":[101,102]}',  '127.0.0.1', 'Mozilla/5.0', 0, 31,  '2026-11-15 11:30:00');

-- 校验：各表数据量
SELECT 'sys_user' AS table_name, COUNT(*) AS rows_count FROM sys_user
UNION ALL SELECT 'sys_role', COUNT(*) FROM sys_role
UNION ALL SELECT 'sys_permission', COUNT(*) FROM sys_permission
UNION ALL SELECT 'sys_user_role', COUNT(*) FROM sys_user_role
UNION ALL SELECT 'sys_role_permission', COUNT(*) FROM sys_role_permission
UNION ALL SELECT 'cms_category', COUNT(*) FROM cms_category
UNION ALL SELECT 'cms_article', COUNT(*) FROM cms_article
UNION ALL SELECT 'sys_operation_log', COUNT(*) FROM sys_operation_log;
