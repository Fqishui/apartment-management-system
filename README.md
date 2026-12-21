# 住宅公寓管理系统（三平台 · 三角色）

毕业设计项目：面向住宅公寓的入住办理与物业服务管理系统。项目在原有「管理端 + 业主双端」的基础上，改造为 **系统管理端 / 物业服务端 / 业主双端** 的三平台结构，并引入 **ADMIN（系统管理员）/ OPERATOR（公寓运营人员）/ OWNER（业主）** 三类角色。

改造过程严格保留原有入住、退房、审批、门禁、智能推荐与智能咨询业务逻辑，不重写核心 Service、不新增业务表；收费模块本期仅保留菜单入口，作为后续独立模块开发。

## 一、平台与角色

| 平台 | 工程目录 | 默认端口 | 登录角色 | 主要职责 |
| --- | --- | --- | --- | --- |
| 系统管理端 | `apartment-system/frontend-admin` | 5173 | ADMIN | 平台治理：系统概览、运营人员账号管理、业主账号查看、登录/操作日志审计、业务与资源全局监管 |
| 物业服务端 | `apartment-system/frontend-property` | 5176 | OPERATOR | 日常业务：业主审核、房源运营、入住/退房办理、住户通行、访客与车辆、公告、智能咨询知识库、运营统计 |
| 业主 PC 端 | `apartment-system/frontend-owner` | 5175 | OWNER | 我的入住与凭证、入住/退房申请、房源与智能推荐、门禁授权、访客车辆、公告、智能咨询 |
| 业主手机端 | `apartment-system/frontend-mobile` | 5174（H5） | OWNER | 与业主 PC 端一致，面向移动端场景 |

管理端侧重「管人与监管」，物业端侧重「办业务」，业主端功能与入口保持改造前一致，仅将审批主体文案统一为「物业」。

## 二、技术栈

- 后端：Spring Boot 3.3.5、MyBatis（注解方式）、MySQL 8.4、JWT 鉴权、Apache POI 报表导出
- 前端（三个 Web 工程）：Vue 3、Vite 5、Element Plus、Pinia、Vue Router、ECharts、Axios
- 手机端：uni-app（Vue 3）+ Vite，编译为 H5
- 智能能力：本地知识库关键词匹配优先 + 智谱 GLM 大模型兜底

## 三、目录结构

```text
apartment-system/
├─ backend/                 # Spring Boot 后端（端口 8080）
│  ├─ src/main/java/com/apartment/
│  │  ├─ account/           # 认证、账号、业主档案
│  │  ├─ application/       # 入住/退房申请与审批
│  │  ├─ room/ notice/ access/ resident/ consultation/ recommendation/
│  │  ├─ statistics/ system/ log/ common/ auth/
│  ├─ src/main/resources/application.yml
│  └─ src/test/java/        # 单元测试（JWT 拦截器、推荐算法等）
├─ frontend-admin/          # 系统管理端（5173）
├─ frontend-property/       # 物业服务端（5176）
├─ frontend-owner/          # 业主 PC 端（5175）
├─ frontend-mobile/         # 业主手机端（H5，5174）
├─ scripts/api-smoke.ps1    # 三平台三角色接口巡检脚本
└─ sql/                     # 数据库脚本（01~04 按顺序执行）
```

## 四、数据库初始化

数据库：`apartment_management`（MySQL 8.4，字符集 `utf8mb4`）。按顺序执行：

```text
sql/01_schema.sql        # 建表与约束
sql/02_seed.sql          # 基础演示数据（账号、楼宇房间、公告、知识库等）
sql/03_seed_extra.sql    # 补充演示数据（咨询记录、访客车辆等）
sql/04_seed_realistic.sql# 更贴近真实的演示数据
```

连接配置位于 `backend/src/main/resources/application.yml`，默认读取环境变量 `MYSQL_USER`、`MYSQL_PASSWORD`，缺省为本机开发环境账号。

## 五、启动步骤

### 1. 后端（8080）

```powershell
cd apartment-system/backend

# 打包（项目路径含中文时不要用 mvn spring-boot:run）
& "C:\Users\a8649\.local\bin\apache-maven-3.9.9\bin\mvn.cmd" -q -DskipTests package

# 运行；GLM_API_KEY 用于智能咨询大模型兜底，未配置时仅知识库匹配
$env:GLM_API_KEY=""
& java "-Dfile.encoding=UTF-8" -jar target\apartment-backend-1.0.0.jar
```

健康检查：`GET http://127.0.0.1:8080/api/health`。

### 2. 三个 Web 前端

```powershell
cd apartment-system/frontend-admin     ; npm install ; npm run dev   # 5173 系统管理端
cd apartment-system/frontend-property  ; npm install ; npm run dev   # 5176 物业服务端
cd apartment-system/frontend-owner     ; npm install ; npm run dev   # 5175 业主 PC 端
```

### 3. 业主手机端（H5）

```powershell
cd apartment-system/frontend-mobile
npm install
npm run dev:h5     # 默认 5173，被占用时自动顺延到 5174
```

生产构建：三个 Web 工程执行 `npm run build`，手机端执行 `npm run build:h5`。

## 六、演示账号

所有演示账号密码均为 `123456`。

| 账号 | 角色 | 说明 |
| --- | --- | --- |
| `admin` | ADMIN | 系统管理员，登录系统管理端（5173） |
| `operator01` | OPERATOR | 公寓运营人员，登录物业服务端（5176） |
| `operator02` | OPERATOR | 公寓运营人员（李静），可同时在线演示多账号协作 |
| `zhangwei` | OWNER | 业主（张伟），已入住 A 栋 101，可演示退房与门禁 |
| `lina` | OWNER | 业主（李娜），存在待审批申请，可演示审批流程 |

登录时前端会固定传入对应入口的角色，后端会校验「账号角色」与「登录入口」是否一致，不一致返回 `403 该账号不能从此入口登录`。

## 七、接口约定与权限边界

### 统一响应

业务接口固定返回 HTTP 200，结果以响应体 `code` 判断：`200` 成功、`400` 参数错误、`401` 未登录/登录失效、`403` 无权限、`404` 资源不存在、`409` 状态冲突。

### 权限矩阵

| 路径前缀 | 允许角色 | 说明 |
| --- | --- | --- |
| `/api/auth/**`、`/api/health` | 公开 | 登录、注册、健康检查 |
| `/api/owner/**` | 仅 OWNER | 业主端全部接口，服务端同时校验数据归属 |
| `/api/operator/**` | ADMIN、OPERATOR | 物业端日常业务接口（管理员令牌同样可访问） |
| `/api/admin/**` | 仅 ADMIN | 管理员专属：系统概览、账号管理、登录/操作日志 |

身份信息统一从 JWT 中解析，接口不接受前端传入的操作人参数。

## 八、接口巡检

后端启动后可执行三平台三角色巡检脚本（含登录、角色入口校验、权限矩阵、业主端、物业运营端、管理端、异常分支共 68 项）：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File apartment-system\scripts\api-smoke.ps1
```

脚本输出每项 `PASS/FAIL` 与汇总结果，存在失败项时以非 0 退出码结束。

## 九、其他说明

- 运行期生成文件（导出报表、入住凭证等）位于 `backend/data/files`，已在 `.gitignore` 中排除。
- 三个 Web 工程使用独立端口与独立本地存储键，可在同一浏览器同时登录不同角色。
- 收费业务模块当前为占位页面，规划包含账单生成、在线缴费、押金结算与收费统计，后续独立开发。
