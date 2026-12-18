# Campus-Flea-Market（环校集）

> 一个朴素的大学生作业 —— 《Java Web 开发技术》课程项目：校园二手物品交易平台

---

## 项目介绍

**环校集**是一个基于原生 Java Web 技术栈开发的校园二手物品交易平台，服务于校内闲置物品的发布、筛选、沟通咨询与线下交接记录，形成“**发布提交 → 管理员审核 → 浏览检索 → 留言咨询 → 下单预订 → 卖家接单 → 线下面交确认**”的完整业务闭环。

### 核心角色与功能

* **访客**：逛集市浏览在售商品，支持按关键词、分类、新旧程度、价格区间组合筛选与排序；查看商品详情、图片与历史咨询留言；支持注册新普通账号。
* **普通用户（买家 / 卖家）**
  * **卖家能力**：发布闲置（含分类、原价、售价、生产日期、新旧程度、物品简介及 5 MiB 以内图片）、编辑商品（保存后重新待审）、主动撤下、删除无历史订单商品、在订单页接受订单。
  * **买家能力**：在在售商品详情页发表留言咨询、创建购买订单（自动预订商品）、在线下面交后确认成交；买卖双方均可在未成交前取消订单并恢复商品在售状态。
  * **个人中心**：修改昵称、邮箱与联系电话，查看名下发布的商品及审核/下架备注。
* **管理员**：审核待审商品（通过或填写原因退回）、违规下架在售/已预订商品（已预订商品将同步取消未完成订单）、启用或停用普通用户账号、查询全站订单与已成交记录。

### 工程与安全设计

* **分层结构**：采用 `JSP + Servlet/Filter + DAO/JDBC` 经典 MVC 分层，视图置于 `WEB-INF/views/` 下禁止直接访问，写请求遵循 PRG（Post-Redirect-Get）模式。
* **并发与事务**：下单、接单、成交确认、违规下架等操作均在 JDBC 手动事务中通过 `SELECT ... FOR UPDATE` 行锁保护状态机流转，配合数据库 `CHECK` 约束与外键确保数据一致。
* **安全防护**：`PBKDF2WithHmacSHA256` 加随机盐口令摘要、Session 与 `HttpOnly` Cookie（`MARKET_AUTH`）双重绑定校验、全站 POST 请求 CSRF 令牌验证、`<c:out>` 转义防 XSS、图片文件头魔数校验（JPG / PNG / WebP）。

---

## 技术栈

| 类别 | 技术 / 版本 | 说明 |
| :--- | :--- | :--- |
| 开发语言与构建 | Java 17 / Apache Maven 3.9.11 | 实测 JDK 21.0.7，Maven 打包产物 `target/campus-market.war` |
| Web 容器 | Apache Tomcat 9.0.124 | 基于 `javax.servlet`（Tomcat 9.x 兼容） |
| 后端技术 | Servlet 4.0（`javax.servlet-api` 4.0.1）、Filter、JDBC | `BaseServlet` 统一分发、`AuthFilter` 全站安全拦截 |
| 视图与前端 | JSP 2.3、JSTL 1.2、EL、原生 CSS3 / JavaScript | 公共片段复用（`*.jspf`），前端确认拦截与上传图片预览 |
| 数据库 | MySQL 8.0.40、`mysql-connector-j` 8.4.0 | `utf8mb4` 字符集，`campus_market` 共 6 张业务表 |

---

## 项目目录

```text
Campus-Flea-Market/
├─ pom.xml                                  # Maven 工程与依赖配置（WAR 打包）
├─ readme.txt                               # 课程提交版运行环境与演示流程说明
├─ README.md                                # 仓库说明文档
├─ database/
│  └─ campus_market.sql                     # MySQL 8.0 库表结构（6 张表）、演示数据与商品图片
└─ src/main/
   ├─ java/cn/edu/xaufe/market/
   │  ├─ web/                               # 控制与拦截层（Filter / Servlet）
   │  │  ├─ AuthFilter.java                 # 编码、安全响应头、Session+Cookie 鉴权与 CSRF 校验
   │  │  ├─ BaseServlet.java                # Servlet 抽象基类（请求分发与异常统一转发）
   │  │  ├─ HomeServlet.java                # 根路径重定向至 /market
   │  │  ├─ AuthServlet.java                # 登录、注册与退出（/login, /register, /logout）
   │  │  ├─ MarketServlet.java              # 集市多条件检索与排序（/market）
   │  │  ├─ ItemServlet.java                # 商品详情与留言咨询（/item）
   │  │  ├─ ImageServlet.java               # 按商品可见范围输出图片流（/image）
   │  │  ├─ PublishServlet.java             # 商品发布/编辑与 Multipart 图片魔数校验（/publish）
   │  │  ├─ ProfileServlet.java             # 个人中心资料修改、下架与删除（/me）
   │  │  ├─ OrdersServlet.java              # 订单查询与下单/接单/成交/取消流转（/orders）
   │  │  └─ AdminServlet.java               # 管理员审核、下架、用户启停与记录查询（/admin）
   │  ├─ dao/                               # 数据访问层（JDBC / 事务）
   │  │  ├─ Sql.java                        # 连接管理、手动事务回滚与参数化查询封装
   │  │  ├─ UserDao.java                    # 用户认证查询、注册、资料维护与状态管理
   │  │  ├─ ProductDao.java                 # 分类、集市检索、商品全生命周期与留言数据访问
   │  │  └─ TradeDao.java                   # 订单创建、行锁状态流转与成交记录写入
   │  └─ util/                              # 工具与校验层
   │     ├─ Database.java                   # 读取环境变量打开 JDBC 连接
   │     ├─ DomainException.java            # 携带 HTTP 状态码的业务异常
   │     ├─ Forms.java                      # 表单参数提取与正则/边界校验
   │     └─ Passwords.java                  # PBKDF2 口令哈希生成与恒定时间校验
   └─ webapp/
      ├─ assets/                            # 静态资源
      │  ├─ market.css                      # 全站统一样式表
      │  ├─ market.js                       # 提交二次确认弹窗与本地图片预览校验
      │  └─ market-hero.webp                # 集市首页横幅配图
      └─ WEB-INF/
         ├─ web.xml                         # 会话配置、404/405/500 错误页及 JSP 编码配置
         └─ views/                          # 受保护的 JSP 视图层
            ├─ fragments/                   # 公共片段（tags/head/foot/csrf/orders-list.jspf）
            ├─ market.jsp                   # 逛集市主页面
            ├─ item.jsp                     # 商品详情与留言咨询页
            ├─ publish.jsp                  # 商品发布与编辑页
            ├─ me.jsp                       # 个人中心页
            ├─ orders.jsp                   # 我的订单页
            ├─ admin.jsp                    # 管理后台页
            ├─ login.jsp                    # 登录页
            ├─ register.jsp                 # 注册页
            └─ error.jsp                    # 统一错误提示页
```

---

## 快速启动

### 1. 导入数据库

使用具备建库权限的 MySQL 8.0 账号导入初始化脚本（含表结构、分类、演示账号与演示商品图片）：

```bash
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < database/campus_market.sql
```

### 2. 构建 WAR 包

```bash
mvn clean package
```

构建完成后生成 `target/campus-market.war`，将其复制到 Tomcat 9.x 的 `webapps/` 目录。

### 3. 配置环境变量并启动 Tomcat

以 Windows CMD 为例：

```bat
set "MARKET_DB_URL=jdbc:mysql://127.0.0.1:3306/campus_market?useUnicode=true&characterEncoding=UTF-8&connectionTimeZone=Asia/Shanghai"
set "MARKET_DB_USER=root"
set "MARKET_DB_PASSWORD=YOUR_DB_PASSWORD"
"%CATALINA_HOME%\bin\catalina.bat" run
```

启动后访问：`http://localhost:8080/campus-market/`

### 4. 演示账号

| 角色 | 用户名 | 密码 |
| :--- | :--- | :--- |
| 普通用户（卖家） | `seller` | `Seller@123` |
| 普通用户（买家） | `buyer` | `Buyer@123` |
| 管理员 | `admin` | `Admin@123` |
