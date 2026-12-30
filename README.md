# FixFlow 维修服务管理平台

面向家电/设备维修服务企业的全流程数字化 SaaS 平台，覆盖「客户报修 → 受理审核 → 智能派单 → 上门服务 → 配件领用 → 报价收款 → 合同保养 → 售后评价回访 → 经营分析」的完整闭环，并内置多租户隔离、平台运营（租户/套餐/订单）与系统管理能力。

## 演示视频

一段约 4 分 40 秒的全功能演示视频，含**中文语音讲解**与**中文字幕**，依次展示登录、经营看板、客户、设备、工单全流程、派单推荐、上门服务、配件库存、财务结算、合同保修、售后评价、AI 维修中心、经营分析、通知、系统管理、平台管理、技师移动工作台与客户在线报修共 19 个场景。

<video src="docs/demo/fixflow-demo.mp4" controls preload="metadata" width="100%"></video>

> 若当前页面无法直接播放，可点击下方链接下载或在新标签页打开：[下载全功能演示视频（MP4，约 6.6 MB）](docs/demo/fixflow-demo.mp4)

## 功能截图

### 登录与经营看板

| 登录工作台（多角色演示账号） | 经营看板（实时统计与图表） |
| --- | --- |
| ![登录](docs/screenshots/01-login.png) | ![经营看板](docs/screenshots/02-dashboard.png) |

### 客户与设备资产

| 客户管理 | 设备资产 |
| --- | --- |
| ![客户管理](docs/screenshots/03-customer.png) | ![设备资产](docs/screenshots/04-device.png) |

### 工单、派单与上门服务

| 工单管理 | 工单详情（状态时间线 / 报价收款） |
| --- | --- |
| ![工单管理](docs/screenshots/05-workorder.png) | ![工单详情](docs/screenshots/06-workorder-detail.png) |

| 派单调度（智能推荐） | 上门服务 |
| --- | --- |
| ![派单调度](docs/screenshots/07-dispatch.png) | ![上门服务](docs/screenshots/08-service.png) |

### 库存与财务

| 配件库存 | 财务结算 |
| --- | --- |
| ![配件库存](docs/screenshots/09-inventory.png) | ![财务结算](docs/screenshots/10-finance.png) |

### 合同与售后

| 合同保修 | 售后评价 |
| --- | --- |
| ![合同保修](docs/screenshots/11-contract.png) | ![售后评价](docs/screenshots/12-aftersale.png) |

### AI、分析与通知

| AI 维修中心 | 经营分析 |
| --- | --- |
| ![AI 维修中心](docs/screenshots/13-ai.png) | ![经营分析](docs/screenshots/14-analysis.png) |

| 通知消息 | 系统管理（用户 / 权限） |
| --- | --- |
| ![通知消息](docs/screenshots/15-notification.png) | ![系统管理](docs/screenshots/16-system.png) |

### 平台管理、移动端与公开报修

| 平台管理（租户管理） | 技师移动工作台 |
| --- | --- |
| ![平台管理](docs/screenshots/17-platform.png) | ![技师移动工作台](docs/screenshots/18-mobile.png) |

| 客户在线报修 | |
| --- | --- |
| ![客户在线报修](docs/screenshots/19-public-repair.png) | |

## 功能概览

| 模块 | 能力 |
| --- | --- |
| 经营看板 / 经营分析 | 今日新增、待派单/待接单、待上门/服务中、超时工单、营收与未收金额、完成率、平均处理时长、工单/收款趋势、状态与故障分布、技师负载、满意度趋势、配件消耗 |
| 客户管理 | 客户档案 CRUD、详情（设备/工单/合同/跟进）、重复客户检测与合并、CSV 导入导出、跟进记录 |
| 设备资产 | 设备档案与分类管理、保修信息、设备历史与关联工单 |
| 工单管理 | 全流程状态机：创建 → 审核 → 派单/转派 → 接单/拒单 → 出发 → 到达 → 发起报价 → 提交复核 → 复核通过 → 收款 → 完成/关闭；支持撤销、重开、改优先级、服务记录、照片、电子签名、评价、派单记录 |
| 派单调度 | 待派单池、技师档案（技能/等级/区域/负载）、排班、评分排序的派单推荐（技能、区域、负载、可接单状态、历史评分）与 AI 辅助建议 |
| 上门服务 | 技师现场工作台：到达/出发、维修记录、现场照片上传、客户电子签名、完成并提交复核、AI 辅助诊断 |
| 配件库存 | 多仓库库存总览与预警、配件档案、库存流水、入库/出库/退料/报损/调拨/盘点（出库行锁防超卖） |
| 财务结算 | 报价单版本与审批流（草稿 → 提交 → 审批 → 发送 → 客户确认/拒绝）、收款登记（幂等键）、退款、对账汇总、支付渠道配置状态 |
| 合同保修 | 维保合同 CRUD、生效自动生成保养计划、终止取消计划、计划生成工单/完成/取消、设备保修判定（合同优先于设备保修） |
| 售后评价 | 客户评价与评分分布统计、投诉登记与处理、回访登记 |
| AI 维修中心 | 故障诊断推荐、智能问答、派单建议、工单总结、知识库文章与故障案例、AI 调用记录；未配置大模型时降级本地知识库并明确标识 |
| 通知消息 | 站内通知列表、未读数、标记已读/全部已读 |
| 系统管理 | 用户、角色（菜单权限树）、菜单、部门、字典、操作日志、登录日志、企业设置（套餐额度/功能/数据导出 ZIP） |
| 平台管理 | 租户审核/驳回/禁用/启用/注销/续费、套餐管理、平台订单与线下收款确认、平台统计 |
| 公开端与移动端 | `/repair/:tenantCode` 客户在线报修（图形验证码、进度查询）、`/mobile` 技师移动工作台 |

## 技术栈

- **后端**：Java 21、Spring Boot 3.3.5、Spring Security + JWT（jjwt）、MyBatis-Plus、PostgreSQL 17 + Flyway、Redis、springdoc-openapi（Swagger UI）、Lombok、AOP 操作日志
- **前端**：Vue 3.5、TypeScript 5.6、Vite 6、Element Plus 2.9、Pinia、Vue Router 4、ECharts 5
- **部署**：Docker 多阶段构建 + Nginx + Docker Compose（PostgreSQL + Redis + 后端 + 前端）

## 目录结构

```
fixflow/
├── backend/                         # 后端服务（Spring Boot）
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/fixflow/        # controller / service / mapper / entity / dto / vo / config / security / tenant / integration / aspect
│       └── resources/
│           ├── application.yml
│           ├── application-local.example.yml
│           ├── mapper/              # MyBatis XML
│           └── db/migration/        # Flyway：V1 结构、V2 基础数据、V3 签名字段、V4 演示业务数据、V5 技师档案修正
├── frontend/                        # 前端（Vue 3 + Vite）
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── vite.config.ts
│   └── src/{api,components,layouts,router,stores,styles,types,utils,views}
├── docs/                            # 演示素材
│   ├── demo/fixflow-demo.mp4        # 带字幕与语音讲解的全功能演示视频
│   └── screenshots/                 # 19 张各功能页面高清截图
├── .env.example                     # 环境变量示例
├── docker-compose.yml               # 容器化一键部署
└── README.md
```

## 快速开始（本地开发）

### 1. 环境要求

- JDK 21、Maven 3.9+
- Node.js 20+（建议 22）与 npm
- PostgreSQL 17（创建数据库 `fixflow`；运行测试另需 `fixflow_test`）
- Redis 6+（用于验证码、登录失败锁定、令牌黑名单、业务单号序列）

### 2. 配置后端

```bash
cp backend/src/main/resources/application-local.example.yml backend/src/main/resources/application-local.yml
```

编辑 `application-local.yml` 填写本地数据库、Redis 密码与 `JWT_SECRET`（至少 32 字节）。该文件已被 `.gitignore` 忽略，**请勿提交真实密码或密钥**。

表格中所有连接信息也可用环境变量覆盖（见 `.env.example`）：`DB_HOST/DB_PORT/DB_NAME/DB_USERNAME/DB_PASSWORD`、`REDIS_HOST/REDIS_PORT/REDIS_PASSWORD`、`JWT_SECRET`、`SERVER_PORT` 等。

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

- 默认端口 `8080`，可用 `SERVER_PORT` 覆盖；Flyway 启动时自动执行 `V1`–`V5` 迁移并写入演示数据。
- 前端 `vite.config.ts` 的开发代理默认指向 `http://localhost:18080`。若使用默认 `8080`，请修改 `frontend/vite.config.ts` 的代理端口，或以 18080 启动后端：

```bash
# Linux/macOS
SERVER_PORT=18080 mvn spring-boot:run
# Windows PowerShell
$env:SERVER_PORT="18080"; mvn spring-boot:run
```

- 接口文档：`http://localhost:8080/swagger-ui.html`（或实际端口），OpenAPI JSON：`/v3/api-docs`。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问终端显示的地址（默认 `http://localhost:5173`，端口被占用时 Vite 会自动递增）。前端通过相对路径 `/api`、`/files` 请求后端，由 Vite 代理转发。

### 5. 生产构建

```bash
# 后端可执行 Jar
cd backend && mvn -DskipTests package
# 前端类型检查 + 构建（产物在 frontend/dist）
cd frontend && npm run build
```

## 演示账号

所有内置账号初始密码均为 `123456`（请在生产环境及时修改）。登录页企业编码：演示租户 `demo`，平台 `platform`。

| 企业编码 | 用户名 | 角色 |
| --- | --- | --- |
| demo | admin | 企业管理员（全部业务 + 系统管理） |
| demo | boss | 老板（全部业务菜单） |
| demo | dispatcher | 调度员（派单/排班等） |
| demo | finance | 财务人员（报价/收款/退款/对账） |
| demo | warehouse | 仓库管理员（库存/配件） |
| demo | service | 客服（工单/售后/回访） |
| demo | tech1 / tech2 / tech3 | 维修技师（上门服务、技师工作台） |
| demo | customer1 | 普通客户（报修、评价、进度查询） |
| platform | superadmin | 平台超级管理员（租户/套餐/订单/平台统计） |
| platform | operator | 平台运营 |

- 技师移动工作台：`/mobile`（建议使用 `tech1` 登录查看）。
- 客户在线报修入口：`/repair/demo`（登录页底部也有入口）。

## 演示数据说明

Flyway 迁移会依次执行：

1. `V1__init_schema.sql`：全部业务表、索引与约束（`tenant_id` 多租户、金额 `NUMERIC(18,2)`、逻辑删除等）。
2. `V2__init_data.sql`：套餐、菜单权限、平台/演示租户、角色、部门、演示账号、配件库存、基础客户/设备与知识库文章等。
3. `V3__add_order_signature.sql`：工单表补充客户签署字段。
4. `V4__demo_business_data.sql`：为 `demo` 租户补充用于界面演示的客户、设备、14 条各状态工单（含历史已完成/待派单/待接单/服务中/待报价/待确认/待复核/待收款/已取消等）、报价单、收款与退款、服务记录与电子签名、评价、投诉、回访、合同与保养计划、故障案例、AI 调用记录、站内通知及平台演示订单（时间均以执行迁移时刻为基准相对生成）。
5. `V5__fix_technician_profile_seed.sql`：修正 V2 中 `tech3` 技师档案技能等级与服务区域列错位。

## 测试

后端集成测试位于 `backend/src/test/java/com/fixflow/FixFlowIntegrationTest.java`，使用独立数据库 `fixflow_test` 与 Redis db 15（配置见 `backend/src/test/resources/application-test.yml`），每次运行会 `Flyway clean + migrate`，**请勿将测试库指向开发/生产库**。

```bash
cd backend
mvn test
```

覆盖 9 个用例：空库 Flyway 迁移与种子断言；认证、权限、登出令牌黑名单与登录失败锁定；多租户数据隔离；工单全流程（状态机、派单推荐、报价审批、部分收款、幂等、退款）；库存并发扣减不超卖；合同保修优先级与保养计划；AI 未配置降级本地知识库；公开在线报修与验证码/进度查询；看板统计、租户信息与 ZIP 导出。

前端类型检查与构建：

```bash
cd frontend
npm run build
```

## 集成与降级策略

- **AI 大模型**：通过 `AI_PROVIDER / AI_BASE_URL / AI_API_KEY / AI_MODEL` 配置；未配置（默认 `none`）时调用 `local-knowledge` 本地知识库检索，响应中标注 `fallback=true`、`provider=local-knowledge`，并在界面提示“AI 未配置 · 本地知识库降级”，不伪造大模型结果。
- **短信**：未配置（默认 `none`）时明确返回未配置状态，不伪造发送成功。
- **在线支付**：`WECHAT / ALIPAY` 等在线渠道未接入时调用会明确失败并提示未配置，不生成虚假支付流水；线下收款（`CASH / BANK` 等）可登记流水，支持幂等键防重复提交。
- **API Key 与渠道密钥**：仅通过后端环境变量 / 本地配置注入，前端不接触任何第三方密钥。

## 容器化部署

根目录提供 `Dockerfile`（前后端各一份）、`frontend/nginx.conf` 与 `docker-compose.yml`，包含 PostgreSQL、Redis、后端、前端（Nginx 托管静态资源并反向代理 `/api`、`/files`、`/ws` 及接口文档）。

```bash
cp .env.example .env
# 修改 .env 中的 DB_PASSWORD、REDIS_PASSWORD、JWT_SECRET 等，切勿使用默认口令上生产
docker compose up -d --build
```

- 访问 `http://localhost:8080`（可通过 `FRONTEND_PORT` 调整映射端口）；数据库与上传文件分别持久化在 `fixflow_pgdata`、`fixflow_uploads` 卷。
- 首次启动由后端 Flyway 自动建表并初始化演示数据；容器内使用 `SPRING_PROFILES_ACTIVE=prod`，完全由环境变量驱动配置，不需要 `application-local.yml`。
- 说明：本仓库的 Docker 构建文件已按上述结构准备，但当前开发环境未执行镜像构建与容器启动验证；如拉取基础镜像受网络限制，请配置镜像源后重试。

## 安全与运维提示

- 生产环境必须修改所有演示账号密码、`JWT_SECRET`、数据库与 Redis 密码。
- 不要提交 `backend/src/main/resources/application-local.yml`、`.env`、上传目录与日志；仓库 `.gitignore` 已默认排除。
- 多租户隔离：所有业务查询经 MyBatis-Plus 租户拦截器附加 `tenant_id` 条件，跨租户访问返回 404/空数据。
- 关键一致性：工单状态流转只经 Service 业务方法执行并记录状态日志；库存出库使用行锁防止并发超卖；报价/收款/退款/平台续费支持幂等键；操作日志由 AOP 记录。
- 文件访问：上传文件保存在 `uploads/` 目录，通过 `/files/**` 访问；生产环境可替换对象存储适配器并配置 `STORAGE_PUBLIC_BASE_URL`。
