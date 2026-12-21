# 第三轮考核施工中

> 本仓库正在从上一轮「带登录的待办小项目」升级为**工作室周边商城后端**（对应 `learn-backend/docs/3-交易闭环.md`）。下方先保留可运行的第二轮基线与验证证据，第三轮功能边做边补。

## 第三轮功能预告（按原文五个模块）

| 模块 | 要做的事 |
|---|---|
| 用户 | 沿用注册 / 登录 / 退出 / 资料；新增 RBAC 角色权限、双 Token（Access 访问 + Refresh 续期）、收货地址增删改查与默认地址 |
| 商品 | 类目、商品、SKU 三级维护；商品上架 / 下架；SKU 自带编号、规格、价格、上下架 |
| 浏览 | 分页看已上架商品，详情看可选 SKU 与价格 |
| 购物车 | 加购（同 SKU 合并数量）、查看、改数量、移除、勾选部分结算 |
| 订单 | 结算预览、创建（`requestId` 幂等、服务端计价、快照、本地事务）、列表 / 详情 / 取消、管理端查询 |
| mock 支付 | 模拟成功 / 失败并查记录；金额由服务端读；同一订单只能成功一次；与取消互斥、状态一致 |

**明确不做**（原文写明）：真实支付、库存、发货、售后、多商家入驻、活动、完整商城前端、角色管理后台、多设备会话管理、回调 / 对账 / 退款。

**本轮新增必做**：`Dockerfile` + `compose.yaml`（上一轮 Docker 是选学、未做，本轮补齐）；Token 有效期与失效方案写入本 README；保留第三轮 Git 标签或 Release。

**施工进度**：第一刀完成——`HelloController` 按模块拆成 `AuthController` / `UserController` / `TodoController`，接口路径与逻辑一字未改，48 项测试全绿。下一步：双 Token 鉴权。

---

## 项目现状（第二轮基线）

Spring Boot + MySQL + MyBatis-Plus：注册 / 登录 / Session 鉴权 / 改密码 / 个人信息 / 待办增删改查，配原生 HTML + JS 页面。对应 `learn-backend/docs/2-后端基础.md`。

> **AI 辅助说明（如实披露）**：借助 AI 助手 **WorkBuddy**——`pom.xml` 依赖、新增方法（`Result`、参数校验、测试类）由其给方案和 import 清单，我亲手敲入改造；本 README 与 `openapi.json` 由其协助整理，概念讲解与排错也由其协助。我本人承担每处改动的实现与理解、正常 / 边界 / 失败的本机验证、Apifox 调试、浏览器操作、重启验证及最终取舍。对应原文两点：「提交时要能解释自己的实现」，以及「用 AI 排错要给出环境版本、尝试、预期与实际错误并验证结论」。

### 技术栈

Spring Boot 3.5.0（Java 17+，本机实测 JDK 25）、MyBatis-Plus 3.5.19、MySQL 8、spring-security-crypto（BCrypt）、原生 HTML/JS、Apifox、JUnit 5 + Mockito。

### 启动前准备

1. **建库建表**：执行根目录 `schema.sql`，建 `todo_practice` 库及 `todo_user`、`demo_todo` 两张表。
2. **配置密码**：复制 `application.example.properties` 为 `application.properties`，只保留 `spring.datasource.password=${TODO_DB_PASSWORD}`；IDEA 运行配置 `DemoApplication` → **Edit Configurations...** → **Environment variables** 加 `TODO_DB_PASSWORD` = 你的 MySQL root 密码（不写进仓库）。
3. **启动 / 停止**：Run `DemoApplication`；停止点 IDEA 红色方块。改 Java 代码要重启；只改静态页面 Build Project 即可。浏览器打开 <http://localhost:8080/index.html>。

> **跑测试前注意**：`IntegrationTest` 是唯一用真实 Spring 容器 + 真实 MySQL 的用例，写死用 `zhangsan` / `888888` 登录，而 `schema.sql` 只建空表、不插用户。空库直接跑全部会有 1 个失败，其余 47 个用 Mockito 假对象、不连库。**想 48 项全绿**：先启动应用，注册 `zhangsan` / `888888`，再跑测试。这是该测试对**预置数据**的明确依赖，已知取舍、非代码缺陷。

### 接口清单

| 方法 | 路径 | 说明 | 需登录 |
|---|---|---|---|
| POST | `/register` | 注册，Body `{"username":"...","password":"..."}` | 否 |
| POST | `/login` | 登录，成功写 Session | 否 |
| POST | `/changePassword` | 改密码，Body `{"oldPassword":"...","newPassword":"..."}` | 是 |
| GET / PUT | `/me` | 查看 / 改资料（哈希以 `******` 掩码替代） | 是 |
| GET | `/whoami` | 当前登录用户 | 否 |
| GET | `/logout` | 退出，作废整个 Session | 是 |
| GET / POST / PUT | `/todo` | 列表 / 新增 / 修改 | 是 |
| GET / DELETE | `/todo/{id}` | 详情 / 删除 | 是 |

前端不传 owner，后端从 Session 盖章；查 / 改 / 删都校验 owner 防越权。除查询类外，8 个写接口统一返回 `Result`：`{"ok":true,"msg":"注册成功"}`，成功失败都给具体原因、不暴露内部细节。

### Apifox

导入 `openapi.json` 时选 **OpenAPI / Swagger**（不是 Postman / cURL），勾选「导入 Servers 为环境」和「自动生成调试用例」，得账号(7) + 待办(5) 共 12 接口。本项目靠 **Cookie 里的 JSESSIONID** 记登录：先调 `/login` 存 Cookie，再调 `/todo` 才能过门卫。交付文件 `todo-practice-cases.apifox.json` 为 Apifox 格式、含已保存用例；**账号密码均为占位值**（`demo_apifox` / `示例密码`），真实凭据 0 残留。本机已验证正常 / 未登录 / 越权三类，越权用例只发请求、不点保存。

### 自动化测试（13 类 / 48 用例，本机全绿）

BcryptTest（哈希）、RegisterTest（存哈希 / 重复 / 空参）、LoginTest（成功 / 错密码 / 用户不存在）、LogoutTest（Session 作废）、ChangePasswordTest、ProfileTest（掩码 / 伪造字段）、GateTest（未登录拦截）、OwnerTest（越权删 / 查 / 改）、DbFailureTest（写库返回 0 不谎报成功）、TodoCrudTest（owner 盖章 / 条件查询）、InvalidParamTest（空标题 / null id 在查库前拦）、IntegrationTest（真实容器登录，依赖预置账号）、DemoApplicationTests（冒烟）。每方法上方一行中文批注；断言用 `isOk()` 并配 `verify(..., never())` 确认数据库未被误改。JDK 25 下 Mockito 会打印动态挂载 agent 的 WARNING，属环境提示、不影响断言。

### 设计说明

- **密码不存明文**：注册 `BCrypt.hashpw`，登录 `BCrypt.checkpw`，哈希固定 60 字符。
- **Session 门卫**：登录写 `loginUser` 属性，受保护接口先查它，退出 `session.invalidate()`。
- **owner 隔离**：新增 `todo.setOwner(me)`；改 / 删前 `selectById` 比对 owner；列表用 `QueryWrapper.eq("owner", me)`。
- **分层**：Controller 处理请求 / 鉴权，Mapper 负责 SQL，实体 `Todo`/`User` 承载数据，`index.html` 展示；Controller 已按模块拆分。
- **配置外置**：数据库密码走环境变量 `TODO_DB_PASSWORD`，`.gitignore` 忽略 `.idea`，明文不进 Git。
- **异常与日志边界**：`register` 的 catch 把异常原文打到**服务端本地控制台**供排查，接口始终返回笼统提示「注册失败，用户名可能已存在」，不回传异常 / SQL / 凭据。如实说明：控制台日志未做脱敏过滤，是练习项目的简化。
- **Hikari 懒加载**：启动时不连库，首次访问接口才暴露密码错误，冒烟测试绿不代表密码对。

### 第二轮要求核对

| 考核块 | 状态 | 说明 |
|---|---|---|
| 数据库 | 完成 | 自建表 + `schema.sql` + 重启数据保留 |
| TodoList | 完成 | 增删改查 / 列表 / 详情；非法参数返回 `ok=false` |
| 网页登录与鉴权 | 完成 | 注册 / 登录 / 退出 / 资料 / 改密码 + 未登录拦截 + owner 隔离 |
| Apifox 文档与调试 | 完成 | 12 接口 + 用例，导出脱敏；验证正常 / 未登录 / 越权 |
| Docker | 选学，未做 | 已提供本机启动 / 停止步骤（第三轮转必做） |
| 测试与异常处理 | 完成 | 48 项通过，含各类失败分支；每用例带中文批注 |
| 提交内容 | 完成 | 独立公开仓库 + 源码 + 脚本 + 配置示例 + 用例 + 测试 + README |

### 已知问题与边界

- 第二轮 Bonus（待办筛选 / 排序分页 / 截止时间、可交互接口文档）未做，Docker 选学未做——均为选做、非必做。
- `GET /todo`、`GET /todo/{id}` 等查询失败返回 `null` 而非 `Result`；`/whoami` 等纯文本接口用 Apifox 按 JSON 校验会误报类型不符，接口本身正确。
- 前端 `Date.now()` 生成 id 同毫秒连点理论上可重复；无 CSRF 防护与登录失败次数限制；未做连接池 / HTTPS。
- 查询接口失败返回空 body、控制台日志未脱敏，均为如实记录的简化边界。

### 目录结构

```text
src/main/java/com/example/demo/
  DemoApplication.java          启动类 + @MapperScan
  AuthController.java           注册 / 登录 / whoami / 退出
  UserController.java           资料 / 改密码
  TodoController.java           待办增删改查
  Todo.java / User.java         实体
  RegisterRequest / ChangePasswordRequest.java  DTO
  Result.java                   写接口统一返回 {ok, msg}
  TodoMapper.java / UserMapper.java
src/main/resources/
  application.properties        配置（密码占位符，本地生成）
  application.example.properties 配置示例（可提交）
  static/index.html             网页遥控器
schema.sql                      建表脚本
openapi.json                    接口定义（Apifox 导入）
todo-practice-cases.apifox.json Apifox 接口 + 调试用例（已脱敏）
README.md                       本文件
```
