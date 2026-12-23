# 住宅公寓管理系统（三平台 · 三角色）

毕业设计项目：面向住宅公寓的入住办理与物业服务管理系统。项目在原有「管理端 + 业主双端」的基础上，改造为 **系统管理端 / 物业服务端 / 业主双端** 的三平台结构，并引入 **ADMIN（系统管理员）/ OPERATOR（公寓运营人员）/ OWNER（业主）** 三类角色。

改造过程严格保留原有入住、退房、审批、门禁、智能推荐与智能咨询业务逻辑，不重写核心 Service；收费业务作为独立模块新增（见第八节）。演示环境采用「展示支付宝收款码 + 业主确认已支付」的方式完成缴费，由系统在事务内模拟核销并生成凭证；真实支付宝通道已按接口隔离实现，默认关闭，切换只需改配置。

## 一、平台与角色

| 平台 | 工程目录 | 默认端口 | 登录角色 | 主要职责 |
| --- | --- | --- | --- | --- |
| 系统管理端 | `apartment-system/frontend-admin` | 5173 | ADMIN | 平台治理：系统概览、运营人员账号管理、业主账号查看、登录/操作日志审计、业务与资源全局监管、财务监管（只读） |
| 物业服务端 | `apartment-system/frontend-property` | 5176 | OPERATOR | 日常业务：业主审核、房源运营、入住/退房办理、住户通行、访客与车辆、公告、智能咨询知识库、运营统计、收费业务 |
| 业主 PC 端 | `apartment-system/frontend-owner` | 5175 | OWNER | 我的入住与凭证、入住/退房申请、房源与智能推荐、门禁授权、访客车辆、公告、智能咨询、缴费中心 |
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
│  │  ├─ finance/            # 收费：收费标准、账单、模拟支付、缴费流水
│  │  ├─ statistics/ system/ log/ common/ auth/
│  ├─ src/main/resources/application.yml
│  └─ src/test/java/        # 单元测试（JWT 拦截器、推荐算法等）
├─ frontend-admin/          # 系统管理端（5173）
├─ frontend-property/       # 物业服务端（5176）
├─ frontend-owner/          # 业主 PC 端（5175）
├─ frontend-mobile/         # 业主手机端（H5，5174）
├─ scripts/
│  ├─ api-smoke.ps1         # 三平台三角色接口巡检脚本
│  └─ finance-smoke.ps1     # 收费与退款接口巡检脚本
└─ sql/                     # 数据库脚本（01~08，初始化顺序见第四节）
```

## 四、数据库初始化

数据库：`apartment_management`（MySQL 8.4，字符集 `utf8mb4`）。按顺序执行：

```text
sql/01_schema.sql        # 建表与约束
sql/02_seed.sql          # 基础演示数据（账号、楼宇房间、公告、知识库等）
sql/03_seed_extra.sql    # 补充演示数据（咨询记录、访客车辆等）
sql/04_seed_realistic.sql# 更贴近真实的演示数据
sql/05_finance.sql       # 收费模块：room 增加 area/monthly_rent，新建收费相关表与种子数据
sql/06_refund.sql        # 退款模块：退款申请/流水表，账单状态扩展 REFUNDING/REFUNDED
```

建表完成后，按下表选择一套演示数据（两者都自包含、可反复执行）：

| 脚本 | 内容 | 适用场景 |
| --- | --- | --- |
| `sql/07_demo_reset.sql` | 精简版：保留基础资料，重建 3 条在住、12 张账单、1 条待审批申请、1 条访客与车辆 | 快速演示、临时重置 |
| `sql/08_demo_full.sql` | 全量版：清空 28 张表后重建完整业务数据（见下） | 论文截图、完整业务演示、答辩 |

`08_demo_full.sql` 的数据规模：4 栋 40 间房（在住 12、空置 26、停用 2）、15 个账号（1 管理员 / 2 物业 / 12 业主）、35 条申请与 61 条审批记录、20 张入住凭证、6 条收费规则与 67 张账单（已缴 42、待缴 22、逾期 3、退款中 1、已退款 1、作废 1）、44 笔缴费流水、3 笔退款、6 个门禁区域与 44 条权限、10 条公告与 27 条阅读记录、8 条访客与 8 条车辆、21 条咨询知识与 16 条对话记录、30 条登录日志与 40 条操作日志。脚本末尾会打印各表行数并做 7 项一致性自检（已缴账单必有一条流水、已入住房间必有在住记录、退款状态与账单状态一致等）。

```powershell
Get-Content .\sql\08_demo_full.sql -Raw -Encoding UTF8 | `
  & "C:\ServBay\packages\defaultsqlserver\current\bin\mysql.exe" -h 127.0.0.1 -P 3306 `
    -uroot --password=你的数据库密码 -D apartment_management
```

连接配置位于 `backend/src/main/resources/application.yml`，默认读取环境变量 `MYSQL_USER`、`MYSQL_PASSWORD`，缺省为本机开发环境账号。

### 演示数据一键重置

`sql/07_demo_reset.sql` 可在演示或答辩前把库恢复到统一初始状态：清空账单、订单、流水、入住、申请、门禁、访客、车辆等交易数据，把房间恢复为空置，并用 seed 中已有账号重建 3 条在住记录、12 张账单（押金/上月房租已缴，当月房租与物业费待缴）、1 条待审批申请、1 条访客与 1 条车辆登记。脚本幂等，可反复执行；不动账号、楼栋、房间基础资料、收费标准、公告与知识库。

```powershell
Get-Content .\sql\07_demo_reset.sql -Raw -Encoding UTF8 | `
  & "C:\ServBay\packages\mysql\8.4\bin\mysql.exe" -h 127.0.0.1 -P 3306 `
    -uroot --password=你的数据库密码 -D apartment_management --default-character-set=utf8mb4
```

执行前建议先备份：`sql/backup/` 下已有历史备份，可用 `mysqldump --databases apartment_management --result-file=sql/backup/xxx.sql` 生成新备份。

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

所有演示账号密码均为 `123456`，来自 `sql/08_demo_full.sql`。

| 账号 | 角色 | 说明 |
| --- | --- | --- |
| `admin` | ADMIN | 系统管理员，登录系统管理端（5173） |
| `operator01` | OPERATOR | 公寓运营人员，登录物业服务端（5176） |
| `operator02` | OPERATOR | 公寓运营人员（何佳琪），可同时在线演示多账号协作 |
| `zhangwei` | OWNER | 业主（张伟），已入住 1 间，3 笔待缴账单（含 1 笔逾期）、6 笔已缴、4 条有效门禁，核心演示账号 |
| `owner02` ~ `owner12` | OWNER | 其余 11 位业主（李静怡、王海涛、陈嘉豪、刘思远、赵雅琴、周文博、吴桐、郑晓东等），分别对应不同楼栋与账单/访客/车辆数据 |

登录时前端会固定传入对应入口的角色，后端会校验「账号角色」与「登录入口」是否一致，不一致返回 `403 该账号不能从此入口登录`，并记录一条 `ROLE_MISMATCH` 登录日志。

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

## 八、收费业务模块

### 数据模型

- `room` 增加 `area`（建筑面积，㎡）、`monthly_rent`（月租金）两列
- 新增 4 张表：`fee_rule`（收费标准）、`bill`（账单）、`payment_order`（支付订单）、`payment_record`（缴费流水）
- 新增退款 2 张表：`refund_request`（退款申请）、`refund_record`（退款流水，只增不改）
- 账单设唯一约束 `(room_id, fee_type, period)`，保证同房间、同费用类型、同所属期不重复开单

### 计费口径

| 费用类型 | 计算方式 |
| --- | --- |
| 房租 `RENT` | 房间 `monthly_rent` |
| 物业费 `PROPERTY` | 房间 `area` × 标准单价（按面积） |
| 押金 `DEPOSIT` | 确认入住时按一个月租金生成，退房办结后自动发起退款 |
| 水费 `WATER` / 电费 `ELECTRIC` | 物业按实际用量手工开单 |
| 停车费 `PARKING` | 固定金额/月 |

收费标准匹配顺序：房间级 > 楼宇级 > 全局；未匹配到规则的房间在生成结果中单独列出。

### 业务流程

1. 物业配置收费标准（类型、适用范围、单价、计费方式）
2. 业主选房申请 → 审批通过 → **确认入住时自动生成首期账单**：押金（1 个月租金）+ 首月房租 + 当期物业费，所属期为入住当月；同一房间同一费用类型同一所属期已存在时自动跳过，重复确认入住不会重复开单
3. 每月在「账单管理」生成本月账单：仅对在住（`stay_status = ACTIVE`）房间开单，已存在的自动跳过，并返回「新增 / 跳过 / 缺少规则」数量
4. 业主在「缴费中心」查看账单，点击缴费后创建订单并确认支付，生成缴费凭证与流水
5. **退房办结时**，若押金账单已缴清，自动生成一条押金退款申请（原因「退房办结，押金原路退回」），由物业审批后完成退款
6. 物业可作废待缴账单、登记线下收款；管理员只读查看应收、实收、逾期等汇总

账单状态：`PENDING` 待缴、`PAID` 已缴清、`REFUNDING` 退款审核中、`REFUNDED` 已退款、`CANCELLED` 已取消；逾期由 `due_date` 与当前日期动态判断，不落库、不计滞纳金。

### 接口

| 前缀 | 允许角色 | 内容 |
| --- | --- | --- |
| `/api/owner/bills`、`/api/owner/payments`、`/api/owner/refunds` | OWNER | 账单列表/详情/汇总、下单、确认支付、缴费流水与凭证、退款申请与记录 |
| `/api/operator/fee-rules`、`/api/operator/bills`、`/api/operator/payments`、`/api/operator/refunds` | ADMIN、OPERATOR | 收费标准维护、批量生成、手工补单、作废、线下收款、流水查询、退费审批 |
| `/api/admin/finance/**` | ADMIN | 财务总览、账单查询、流水查询、退款查询（只读） |

### 支付方式（收款码核销 / 支付宝沙箱）

**演示默认：收款码 + 确认核销。** 业主在缴费中心选择账单 → 弹出支付宝收款码 → 扫码付款后点「我已完成支付」→ `POST /api/owner/payments/{orderNo}/confirm` 在事务内把订单与账单置为已缴、写入缴费流水并生成凭证。

- 收款码图片：业主 PC 端 `frontend-owner/public/images/pay/alipay-qr.jpg`，手机端 `frontend-mobile/src/static/pay/alipay-qr.jpg`，替换图片即可换成自己的收款码。
- 该方式仅做展示与流程演示，系统无法校验真实到账；正式使用需换成商户收款码或接入真实支付通道。

**可选：支付宝沙箱通道。** 设置 `ALIPAY_ENABLED=true` 并注入沙箱 APPID／应用私钥／支付宝公钥（建议写在本地 `secrets/backend.env`，该目录已在 `.gitignore` 中）后，下单会返回收银台表单 `payForm`。

| 项 | MOCK（默认） | ALIPAY（沙箱，可选） |
| --- | --- | --- |
| 下单 | 生成本地订单并返回 `orderNo` | 生成本地订单并返回 `payForm` 收银台表单 |
| 置为已缴 | 前端调 `confirm` 接口（即「我已完成支付」） | 仅平台异步通知 `notify` 或主动查询可入账，前端 `confirm` 会被拒绝 |
| 流水 `pay_method` | `MOCK` | `ALIPAY`，备注记录支付宝交易号 |
| 退款 | 直接写退款流水 | 先调 `alipay.trade.refund`，成功后再落库 |
| 超时订单 | 保留待确认 | 定时任务每 5 分钟关单置 `CLOSED`，账单仍可重新发起 |

开启步骤（沙箱）：

1. 支付宝开放平台创建沙箱应用，取得 APPID、应用私钥、支付宝公钥，并在沙箱应用的「功能列表」中添加所需支付能力
2. 把密钥写入 `apartment-system/secrets/backend.env`（示例见同目录 `*.example`），或用环境变量注入；私钥禁止提交仓库
3. 异步通知需公网可达：本地可用 ngrok / frp 把 8080 暴露为 `https://xxx/api/payment/alipay/notify`；不配置也能靠主动查询入账
4. 用 `scripts/start-backend.ps1 -Restart -Foreground` 重启后端使配置生效
5. 业主点「立即缴费」后前端整页提交收银台表单，支付完成后由 `ALIPAY_RETURN_URL`（默认 `http://localhost:5175/#/bills`）回到账单页，页面自动查单并提示结果
6. `/api/payment/alipay/**` 不走 JWT，安全性依赖验签 + APPID 校验 + 金额校验，这是唯一能把真实渠道订单置为已缴的入口

> 沙箱通道与收款码通道共用同一套订单、账单与流水约束，切换只改配置、不改代码。当前演示环境使用收款码核销，`ALIPAY_ENABLED=false`。


不配置上述变量时接口行为与之前完全一致：确认支付在事务内把订单与账单置为已缴并写流水，`request_key` 唯一约束与「仅更新待缴状态」的条件更新双重防重复。

### 退款（退费）

- 仅 `PAID` 账单可整单退款，不支持部分退款；同一账单同时只允许一条待审批申请
- 流转：`PAID` → 业主申请 → `REFUNDING` → 物业审批通过 → `REFUNDED`；驳回则回到 `PAID`，可再次申请
- 审批在事务内完成：申请置 `APPROVED`、账单置 `REFUNDED` 并写 `refunded_at`、写入 `refund_record`（退款凭证号 `RF...`）
- 审批使用条件更新（`PENDING` / `REFUNDING`），并发请求只会成功一次；原 `payment_order`、`payment_record` 永久保留，不删除历史
- 财务口径：`totalReceived` 只统计 `PAID`，`refundedAmount` / `refundedCount` 单独统计退款金额与笔数

## 九、智能推荐与移动端

### 智能房源推荐

- 四维加权匹配：户型 35%、面积 30%、楼宇 15%、描述特征 20%；未设置的维度不参与计算，剩余权重按比例归一
- 入口：业主 PC 端「房源中心」的「智能推荐」页签、手机端「找房」的「智能推荐」页签；独立路由 `/pages/recommend/recommend` 保留用于兼容旧入口
- 结果展示：匹配分与等级（≥85 高匹配、≥70 较高匹配、其余一般匹配）、逐维得分、可展开的推荐理由，并提示「推荐结果不预留房源」
- 实现：仅对 `VACANT` 房间计算，返回候选总数与 TopN；算法与服务的单元测试见 `WeightedRecommendationAlgorithmTest`、`RoomRecommendationServiceTest`

### 业主手机端（uni-app H5）

- 底部 5 个 tab：首页 / 找房 / 缴费 / 公告 / 我的，图标位于 `src/static/tabbar`
- 首页门户化：实景头图、在住卡片、待缴卡片、六宫格入口（智能推荐、我的申请、入住凭证、门禁、访客、车辆）、推荐房源、最新公告
- 找房：单行筛选条（楼宇 / 状态 / 更多 / 房间号）+ 更多筛选（随数据动态生成的价格档位、面积、户型、朝向、排序）+ 已选条件胶囊（可单项移除或一键清空）+ 筛选条件本地缓存 + 列表骨架屏 + 图片渐进加载 + 详情返回恢复滚动位置
- 缴费：账单列表与详情、收款码 +「我已完成支付」、缴费记录与凭证、退款申请
- 与 PC 端共用同一套后端接口，登录入口固定为 `OWNER`

## 十、接口巡检

后端启动后可执行三平台三角色巡检脚本（含登录、角色入口校验、权限矩阵、业主端、物业运营端、管理端、异常分支共 68 项）：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File apartment-system\scripts\api-smoke.ps1
```

脚本输出每项 `PASS/FAIL` 与汇总结果，存在失败项时以非 0 退出码结束。

收费模块巡检（权限矩阵、业主越权、批量生成幂等、重复与并发支付、作废保护、退款申请/驳回/并发审批、财务汇总自洽）：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File apartment-system\scripts\finance-smoke.ps1
```

收费巡检会在库中留下少量测试账单与退款记录，脚本末尾会打印对应的清理 SQL。

## 十一、其他说明

- 运行期生成文件（导出报表、入住凭证等）位于 `backend/data/files`，已在 `.gitignore` 中排除。
- 三个 Web 工程使用独立端口与独立本地存储键，可在同一浏览器同时登录不同角色。
- 收款码图片随仓库提供（`frontend-owner/public/images/pay/alipay-qr.jpg`、`frontend-mobile/src/static/pay/alipay-qr.jpg`），正式对外发布前建议替换为占位图或商户收款码。
- 本地密钥（支付宝沙箱、智谱 API Key）放在 `apartment-system/secrets/`，该目录已在 `.gitignore` 中排除，请勿提交。
- 收费业务演示采用收款码核销，可通过环境变量切换到支付宝沙箱（见「支付方式」一节）；微信支付、支付对账文件、退款撤销、押金结算与欠费滞纳金未纳入本期范围。
