校园二手物品交易平台
《Java Web开发技术》期末大作业选题 5
信息学院 · 软件2402 · 04 · 姚元乐

一、运行环境

实测环境    Windows 11 / Oracle JDK 21.0.7 / Apache Maven 3.9.11
            Apache Tomcat 9.0.124 / MySQL Community Server 8.0.40
            Google Chrome 158.0.8127.91
编译目标    Java 17，运行使用 JDK 17 或更高版本
开发工具    IntelliJ IDEA 2025.1 或更新版，直接打开 pom.xml 为 Maven 项目
Web 技术    Servlet 4.0、JSP 2.3、JSTL 1.2、JDBC、MySQL Connector/J 8.4.0
兼容说明    使用 Tomcat 9.x，项目依赖 javax.servlet API

二、导入数据库

从解压后的 code 文件夹打开 Windows 命令提示符（CMD），
并使用有建库权限的 MySQL 用户导入 database\campus_market.sql。以下示例
使用本机 MySQL 的标准端口 3306 与 root。输入自己配置的 MySQL 密码。

    mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < database\campus_market.sql

导出文件含 campus_market 库结构、演示数据和商品图片，适用于首次导入
或新库。已有同名业务表时，应另选测试实例或确认现有数据后再操作。

建议为系统单独创建 MySQL 账号。在 MySQL 客户端用管理账号执行以下两行，
把 YOUR_DB_PASSWORD 改为自定密码。数据库账号和下文的网页演示账号分别
用于连接 MySQL 和登录网站。

    CREATE USER 'campus_app'@'127.0.0.1' IDENTIFIED BY 'YOUR_DB_PASSWORD';
    GRANT SELECT, INSERT, UPDATE, DELETE ON campus_market.* TO 'campus_app'@'127.0.0.1';

三、构建和启动

1. 在上述系统源程序目录执行以下命令，得到 target\campus-market.war。
   首次构建时 Maven 会下载项目依赖。
   
       mvn clean package

2. 把 campus-market.war 复制到 Tomcat 的 webapps 目录。以下为 CMD 示例，
   请把 C:\tools\apache-tomcat-9.0.124 替换为 Tomcat 解压路径。

       set "CATALINA_HOME=C:\tools\apache-tomcat-9.0.124"
       copy /Y "target\campus-market.war" "%CATALINA_HOME%\webapps\campus-market.war"

3. 在同一个 CMD 窗口配置数据库连接并启动 Tomcat。请把密码改为步骤二设置
   的值。若 MySQL 端口不是 3306，请同步修改 JDBC URL。

       set "MARKET_DB_URL=jdbc:mysql://127.0.0.1:3306/campus_market?useUnicode=true&characterEncoding=UTF-8&connectionTimeZone=Asia/Shanghai"
       set "MARKET_DB_USER=campus_app"
       set "MARKET_DB_PASSWORD=YOUR_DB_PASSWORD"
       "%CATALINA_HOME%\bin\catalina.bat" run

4. Tomcat 启动后，在浏览器打开 http://localhost:8080/campus-market/ 进入
   商品集市。若 8080 已占用，修改 Tomcat conf\server.xml 的 HTTP Connector
   端口，再按新端口访问。结束演示时在运行窗口按 Ctrl+C 停止 Tomcat。

四、网站演示账号

角色              登录名       密码
普通用户（卖家）  seller       Seller@123
普通用户（买家）  buyer        Buyer@123
管理员            admin        Admin@123

五、演示流程

1. 访客进入集市，按关键词、分类、成色或价格筛选商品。也可注册普通账号。
2. seller 登录后发布带图片的商品，在个人中心查看待审核状态和编辑资料。
3. admin 登录管理后台，审核待审商品。后台还可下架违规商品、启停用户、
   查看订单和已完成的交易记录。
4. buyer 登录后浏览商品详情、提交咨询、下单。seller 在订单页接单，
   buyer 完成线下面交后回到订单页确认完成。交易记录随成交写入数据库。
5. 使用不同浏览器窗口的独立配置或无痕窗口分别登录，便于来回切换角色。

六、目录

code\src\main\java      Servlet、Filter、DAO 和工具类
code\src\main\webapp    JSP、静态资源和 Web 配置
code\database           MySQL 8.0 导出文件
软件2402_04_姚元乐_设计报告.docx           课程设计报告及实际运行截图

商品与页面配图为演示素材。交易以校内线下交接为准，系统记录订单状态。

