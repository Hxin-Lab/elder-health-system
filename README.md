# 养老社区健康管理系统 Elder Health System

基于 Spring Boot 3、Java 17、Vue 3、Element Plus 和 MySQL 8 的智慧养老社区管理平台，支持长者、家属、志愿者、社区管理及超级管理五端协作。

## 主要模块
- 健康指标记录与趋势、风险告警、家属监护和绑定
- 公益及有偿服务任务、志愿者接单、签到签退、服务评价
- 社区活动、公告、SOS、即时通讯与角色权限

## 本地开发
1. 创建 MySQL 数据库 `db_elder_health`，导入 `sql/db_elder_health.sql`。
2. 设置环境变量 `DB_USERNAME`、`DB_PASSWORD` 和自建的强随机 `JWT_SECRET`。
3. 后端：`cd backend && mvn spring-boot:run`。
4. 前端：`cd frontend && npm install && npm run dev`。

公开版保留源码、测试及数据库结构、静态角色和地区字典，未包含历史用户、护理记录、聊天记录或其他业务数据库数据。需要用虚构测试账号及数据进行演示。测试源码中的示例号码已匿名化。
