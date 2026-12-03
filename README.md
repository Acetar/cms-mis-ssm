# cms-mis · 企业级 CMS 内容管理系统

> 本仓库只提交代码、SQL、脚本和运行说明。设计文档、测试记录、答辩材料在课程设计交付目录中，不放入代码仓库。

《JAVA框架技术（一）》课程设计代码实现。基于 Spring 5.3 + SpringMVC + MyBatis-Plus 3.5 的全注解 SSM 架构，实现用户/角色/权限、分类、文章审核发布、操作日志与工作台。

## 1. 环境要求

| 软件 | 版本 |
| --- | --- |
| JDK | 8 / 11（本机用 21 运行，编译目标 1.8） |
| Maven | 3.8+ |
| MySQL | 8.0+ |
| Tomcat | 9.x（`javax.servlet` 4.0） |
| 浏览器 | Chrome / Edge |

## 2. 初始化数据库

```bash
mysql -uroot -p --default-character-set=utf8mb4 < sql/cms_init.sql
```

脚本会重建 `cms_db` 中的 8 张表并写入演示数据。**不要在生产库执行**。

## 3. 一键脚本（Windows）

```bat
scripts\init-db.bat
```

按提示输入 MySQL 用户名，随后输入密码，即可重建数据库。

```bat
scripts\start-local.bat
```

脚本会自动设置 Tomcat 9 路径、复制 WAR、提示输入数据库账号并启动。

## 4. 配置数据库连接

首次运行请复制配置示例：

```bat
copy src\main\resources\jdbc.properties.example src\main\resources\jdbc.properties
```

推荐用环境变量覆盖真实口令：

```bash
set DB_USERNAME=root
set DB_PASSWORD=你的数据库密码
```

Linux/macOS：

```bash
export DB_USERNAME=root
export DB_PASSWORD=你的数据库密码
```

也支持 `DB_URL` 覆盖 JDBC URL。

## 5. 构建

```bash
mvn clean package
```

产物：`target/cms-mis.war`。

运行单元测试：

```bash
mvn test
```

## 6. 部署到 Tomcat 9

1. 将 `target/cms-mis.war` 复制到 `%CATALINA_HOME%\webapps\`；
2. 设置 `DB_USERNAME` / `DB_PASSWORD` 环境变量后启动 Tomcat；
3. 访问：

```text
http://localhost:8080/cms-mis/login.html
```

如果手动使用 Tomcat 9，可在 `bin` 目录下启动：

```bat
set DB_USERNAME=root
set DB_PASSWORD=你的数据库密码
catalina.bat run
```

## 7. 演示账号

| 用户名 | 密码 | 角色 | 能力 |
| --- | --- | --- | --- |
| `admin` | `Admin@123456` | 超级管理员 | 全部功能 |
| `editor` | `Cms@123456` | 内容编辑 | 分类、文章 CRUD，提交审核 |
| `auditor` | `Cms@123456` | 审核员 | 查看、审核、发布/下架 |
| `author` | `Cms@123456` | 作者 | 本人文章创建/编辑/提交 |

> 首次登录后建议修改密码；交付材料中不包含真实生产口令。

## 8. 页面与主要流程

| 页面 | 路径 | 说明 |
| --- | --- | --- |
| 登录/注册 | `/login.html` | 登录、注册作者 |
| 工作台 | `/index.html` | 文章状态统计、分类分布、最近日志 |
| 文章管理 | `/articles.html` | 筛选、分页、批量发布/下架/删除、审核 |
| 文章编辑 | `/article-edit.html` | 新建/编辑、可视化正文、保存草稿、提交审核 |
| 分类管理 | `/categories.html` | 树形分类、搜索/筛选、展开收起、排序、启停、删除保护 |
| 用户管理 | `/users.html` | 用户 CRUD、启停、角色分配、重置密码 |
| 角色权限 | `/roles.html` | 角色列表、权限树、保存后会话失效 |
| 日志审计 | `/logs.html` | 操作日志查询与详情 |
| 个人中心 | `/profile.html` | 账号信息、修改本人密码 |

推荐演示顺序：

1. `admin` 登录 → 工作台 → 用户/角色权限；
2. `editor` 登录 → 分类维护；
3. `author` 登录 → 新建文章 → 保存草稿 → 提交审核；
4. `auditor` 登录 → 审核通过/驳回 → 批量发布/下架；
5. `admin` 查看日志；
6. 用 `author` 访问审核接口，验证 403。

## 9. 接口前缀

```text
http://localhost:8080/cms-mis/api
```

健康检查：`GET /api/health`。

统一返回：

```json
{ "code": 200, "message": "success", "data": {} }
```

分页数据：`{ current, size, total, pages, records }`。

## 10. 工程结构

```text
src/main/java/com/lab/cms
├── config        Spring / SpringMVC / Servlet 初始化
├── controller    REST 接口
├── service       业务接口
├── service/impl  业务实现（事务、状态机）
├── mapper        MyBatis-Plus Mapper
├── entity        8 张表实体
├── dto           入参对象
├── vo            出参对象
├── common        Result / PageResult / 异常 / 错误码
├── security      LoginUser / 权限注解 / BCrypt / 会话注册
├── interceptor   登录拦截器
├── aspect        权限、操作日志、请求日志切面
└── handler       审计字段自动填充
```

## 11. 常见问题

| 现象 | 处理 |
| --- | --- |
| 启动报数据库连接失败 | 检查 `DB_USERNAME` / `DB_PASSWORD` 环境变量，确认 `cms_db` 已初始化 |
| 登录 500 且日志提示 read-only | 确认 `AuthServiceImpl.login` 有 `@Transactional`（已修复） |
| 中文乱码 | 数据库/连接使用 `utf8mb4`，源码 UTF-8 |
| 静态页面 404 | 确认上下文为 `/cms-mis`，WAR 名 `cms-mis.war` |
| 分页不生效 | 检查 `SpringConfig` 是否注册 `PaginationInnerInterceptor` |
| 文章创建提示 `create_time cannot be null` | 检查 `MyMetaObjectHandler` 是否注入 `GlobalConfig` |
| 权限变更后旧页面仍可用 | 后端会使目标用户会话失效，重新登录即可 |
