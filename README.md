# demo — 带登录的待办小项目

Spring Boot + MySQL + MyBatis-Plus 练习项目：注册 / 登录 / Session 鉴权 / 修改密码 / 个人信息 / 待办增删改查，配一个原生 HTML + JS 网页遥控器。对应 west2-online `learn-backend`「电商第一轮：数据库、TodoList 与网页登录」考核要求。

> **AI 辅助说明（如实披露）**：开发借助 AI 助手 **WorkBuddy**——`pom.xml` 依赖在其提示下建立；新增方法（`Result`、参数校验、测试类等）先由我提问、它给方案和 import 清单，我亲手敲入改造，其中相当一部分代码由它直接生成；本 README 与 `openapi.json` 接口说明由它协助整理，概念讲解与启动 / 编译 / 编码问题排查也由它协助。我本人承担：每处改动动手实现并理解原理，正常 / 边界 / 失败的本机验证、Apifox 调试、浏览器操作、重启验证及最终取舍。逐条写清，是为对应考核原文的两点——「不要求开始前就掌握所有概念，但提交时要能解释自己的实现」，以及「使用 AI 排查问题时，提供环境版本、当前尝试、预期结果和实际错误；对版本和配置结论进行实际验证」。

## 技术栈

Spring Boot 3.5.0（Java 17+）、MyBatis-Plus 3.5.19、MySQL 8、spring-security-crypto（BCrypt）、原生 HTML/JS、Apifox（文档 + 调试用例）、JUnit 5 + Mockito。

## 启动前准备

1. **建库建表**：执行项目根目录的 `schema.sql`，建 `todo_practice` 库及 `todo_user`、`demo_todo` 两张表。
2. **配置密码**：复制 `application.example.properties` 为 `application.properties`，只保留 `spring.datasource.password=${TODO_DB_PASSWORD}`；在 IDEA 运行配置 `DemoApplication` → **Edit Configurations...** → **Environment variables** 加 `TODO_DB_PASSWORD` = 你的 MySQL root 密码（不要写进仓库）。
3. **启动 / 停止**：Run `DemoApplication`；停止点 IDEA 红色方块（命令行 `Ctrl+C`）。改 Java 代码要重启，只改静态页面 Build Project 或重启让文件进入 `target/classes/static`。

浏览器打开：<http://localhost:8080/index.html>。Docker 为选学、未做，本轮按考核提供上述本机启动 / 停止步骤。

> **给运行本项目的人（尤其要跑测试时）**：`IntegrationTest` 是唯一用**真实 Spring 容器 + 真实 MySQL** 的测试，写死用 `zhangsan` / `888888` 登录，而 `schema.sql` 只建空表、不插用户。所以空库直接跑全部测试时这 1 个用例会失败（登录返回 `ok=false`），其余 47 个用 Mockito 假对象自造数据、不连库，照常通过。**想让 48 项全绿**：先启动应用，在网页（或 `POST /register`）注册 `zhangsan`、密码 `888888`，再跑测试。这是该测试对**预置数据**的明确依赖，是已知取舍、不是代码缺陷；只体验网页则无需这一步。

## 接口清单

| 方法 | 路径 | 说明 | 需登录 |
|---|---|---|---|
| POST | `/register` | 注册，Body `{"username":"...","password":"..."}` | 否 |
| POST | `/login` | 登录，Body 同上，成功写 Session | 否 |
| POST | `/changePassword` | 改密码，Body `{"oldPassword":"...","newPassword":"..."}` | 是 |
| GET | `/me` | 个人信息（密码哈希以掩码 `******` 替代） | 是 |
| PUT | `/me` | 改资料，Body `{"nickname":"...","email":"..."}` | 是 |
| GET | `/whoami` | 当前登录用户 | 否 |
| GET | `/logout` | 退出，作废整个 Session | 是 |
| GET | `/todo` | 当前用户的待办列表 | 是 |
| POST | `/todo` | 新增，Body `{"id":时间戳,"name":"...","done":false,"content":"..."}` | 是 |
| PUT | `/todo` | 修改，Body `{"id":...,"name":"...","done":true}` | 是 |
| GET | `/todo/{id}` | 单条详情，id 在 URL 路径 | 是 |
| DELETE | `/todo/{id}` | 删除，id 在 URL 路径 | 是 |

前端**不传 owner**，后端从 Session 取登录名盖章；查 / 改 / 删都校验 owner，防越权。

**统一返回结构**：除查询类（`GET /todo`、`GET /todo/{id}`、`GET /me`、`GET /whoami`）直接返回数据外，其余 8 个写接口统一返回 `Result`：`{ "ok": true, "msg": "注册成功" }`。`ok` 是成败标记（前端据此判断），`msg` 是具体提示（成功如"注册成功"，失败如"用户名或密码错误""旧密码不正确""请规范输入"），页面直接显示。相比早期只返回 `true/false`，同类失败能给出不同原因，又不暴露内部细节。

## Apifox 导入与调试

1. 新建项目 → 项目设置 → **导入数据** → 选 **OpenAPI / Swagger**（不是 Postman / cURL）→ 选本地 `openapi.json`，勾选「将 Servers 导入为环境」和「为每个接口自动生成调试用例」，得到 `账号`(7) + `待办`(5) 共 12 个接口。
2. 每个接口调通后点右上角**「保存」**固化参数，导出时才会带上。注意本项目靠 **Cookie 里的 JSESSIONID** 记登录：先调 `/login` 成功让工具存下 Cookie，再调 `/todo` 才能过门卫；换环境或重启服务后 Cookie 失效，需重新登录。

> **OpenAPI**：描述接口的标准格式（旧称 Swagger）。一份 `openapi.json` 可被 Apifox / Postman 导入，自动生成文档和调试面板。

**交付文件**：`openapi.json`（接口定义）和 `todo-practice-cases.apifox.json`（Apifox 格式，12 接口 + 已保存用例）。导出时数据格式选 **Apifox**、范围选**全部**，打开**「导出接口调试、单接口用例」**开关，否则只有接口空壳；重新导入选 Apifox 格式上传即可。**安全约定**：提交前确认导出文件与本文档账号密码都是**占位值**（如 `demo_apifox` / `示例密码`），不含真实凭据。

**调试记录（本机实测，占位值）**

| 接口 | 结果 |
|---|---|
| POST /register | 成功 `{"ok":true,"msg":"注册成功"}`；空参数 msg"请规范输入"，重复用户名 msg"注册失败" |
| POST /login | 成功 msg"登录成功" + `Set-Cookie: JSESSIONID`；错密码 msg"用户名或密码错误" |
| GET /whoami | `当前登录：demo_apifox`；退出后 `未登录` |
| POST /todo | 成功 msg"新增成功"，owner 后端盖章；空格标题 msg"请规范输入" |
| GET /todo、GET /todo/{id} | 返回数组 / 单条，owner 正确 |
| PUT /todo | 成功 msg"修改成功"，单条详情复核三个字段全更新 |
| DELETE /todo/{id} | 成功 msg"删除成功"，再查列表变 `[]` |
| GET /me、PUT /me | `passwordHash` 为掩码 `"******"`；PUT 成功 msg"资料更新成功"，改后 GET 是新值 |
| POST /changePassword | 成功 msg"密码修改成功"；旧密码错 msg"旧密码不正确"；新密码可登录、旧密码失效 |
| GET /logout | 成功 msg"已退出登录"，随后 whoami 为 `未登录` |
| 越权：PUT /todo、DELETE /todo/{id} | 登录 A 改 / 删 B 的待办 → `{"ok":false,"msg":"待办不存在或无权修改/删除"}`，数据仍在 |

上表覆盖考核点名的三类验证：**正常**（各成功流程）、**未登录**（退出后 `/whoami` 为"未登录"；受保护接口拦截另由 `GateTest`、`LogoutTest` 覆盖）、**越权**（最后一行）。越权只发请求看结果、**不点保存**（失败用例存进导出文件会成坏用例，故导出 json 无需重生成）。错误提示、浏览器操作、重启数据保留另见下节，不以单次成功响应认定功能完成。

## 功能与测试验证

以下为本机实测（浏览器 / Apifox / MySQL 客户端），账号密码用占位值。功能验证覆盖：注册（哈希入库、空参数与重复被拒）、登录（错密码提示笼统、不暴露用户名是否存在）、改密码（旧密码错不写库，查 `todo_user` 确认 60 位 BCrypt 哈希）、个人信息（掩码哈希不出库、未登录拒绝）、待办门卫 / 新增 / 越权 / 非法参数（校验在查库前，垃圾数据不入库）/ 退出（旧 Cookie 失效）。

**重启验证（数据保留）**：浏览器和 Apifox 各跑一轮增删改查后停服重启 `DemoApplication`，重新登录——待办、昵称 / 邮箱、密码均保留，证明数据落在 MySQL 而非内存。

**自动化测试（JUnit 5 + Mockito，13 类 / 48 用例，本机一次全绿）**

| 测试类 | 覆盖点 |
|---|---|
| BcryptTest | 60 位哈希、明文≠哈希、checkpw 正确 / 错误 |
| RegisterTest | 注册存哈希、重复被拒、空格用户名与空密码分开测 |
| LoginTest | 成功 / 错密码 / 用户不存在（短路防空指针、不盖章） |
| LogoutTest | 退出后 Session 作废、受保护接口被拦、未登录 whoami |
| ChangePasswordTest | 成功（哈希变化）/ 旧密码错 / 未登录 / 库里查无此人 |
| ProfileTest | 掩码哈希 / 未登录拒绝 / 忽略伪造字段 / 查无此人 |
| GateTest | 未登录访问受保护接口被拦 |
| OwnerTest | 越权删除 / 查看 / 修改他人待办均被拒 |
| DbFailureTest | 六个写库接口返回 0 时不伪造成功 |
| TodoCrudTest | 增删改查 + owner 盖章 + QueryWrapper 带 owner + 目标不存在 |
| InvalidParamTest | 空标题 / null id 被拒且不写库不查库 + 三个写接口未登录被拒 |
| IntegrationTest | 真实 `@SpringBootTest` 登录链路，**依赖预置 `zhangsan` / `888888`**（见「启动前准备」提示块） |
| DemoApplicationTests | Spring 上下文能加载（冒烟测试） |

每个方法上方有一行 `// …` 中文批注说明测什么（原有注释不动）。断言用 `result.isOk()` 取成败，并用 `verify(..., never())` 核对数据库未被误改，不只打印响应。

## 设计说明

- **密码不存明文**：注册 `BCrypt.hashpw(raw, BCrypt.gensalt())`，登录 `BCrypt.checkpw(raw, hash)`，哈希固定 60 字符。
- **Session 门卫**：登录写 `loginUser` 属性，受保护接口先查它，退出 `session.invalidate()` 作废整个 Session。
- **owner 隔离**：新增时 `todo.setOwner(me)`；改 / 删前 `selectById` 再比对 owner；列表用 `QueryWrapper.eq("owner", me)`。
- **分层**：Controller 处理请求 / 响应与鉴权，Mapper 负责 SQL 映射，实体 `Todo`/`User`（Model）承载数据，`index.html`（View）展示——MVC 三块职责分开；Controller/Mapper 是 MVC 之外的代码分层。
- **配置外置**：数据库密码放环境变量 `TODO_DB_PASSWORD`，`.gitignore` 忽略 `.idea`，明文不进 Git。
- **异常与日志（对应原文「日志不泄露内部错误细节」「异常应有便于排查的记录」）**：`register` 的 catch 把异常消息用 `System.out.println` 打到**服务端本地控制台**供排查，**返回给接口的始终是笼统提示**「注册失败，用户名可能已存在」，不回传异常原文、SQL 细节或凭据；catch 后返回 `Result.fail`，不吞掉错误后继续报成功。如实说明边界：控制台日志里仍会出现异常原文、未做脱敏过滤，这是练习项目的简化，未完全做到「日志不泄露内部错误细节」。
- **统一返回 Result**：8 个写接口返回 `{ok, msg}`，成功失败都给具体原因；查询类仍直接返回数据。
- **Hikari 懒加载**：启动时可能不连库，第一次访问接口才暴露密码错误（`Access denied`），所以冒烟测试绿不代表密码对。

## 本轮要求核对（对照 `learn-backend/docs/2-后端基础.md`）

| 考核块 | 状态 | 说明 |
|---|---|---|
| 1. 数据库 | 完成 | 自建表 + `schema.sql` 初始化 + 重启数据保留 |
| 2. TodoList | 完成 | 增删改查 / 列表 / 详情齐全；非法参数（空标题、id 为空）返回 `ok=false` + msg"请规范输入" |
| 3. 网页登录与鉴权 | 完成 | 注册 / 登录 / 退出 / 资料 / 改密码 + 未登录拦截 + owner 隔离 |
| 4. Apifox 文档与调试 | 完成 | 12 接口 + 调试用例已导出；导出文件脱敏、只含占位账号密码；已验证正常 / 未登录 / 越权三类 |
| 5. Docker | 选学，未做 | 已提供本机启动 / 停止步骤 |
| 测试与异常处理 | 完成 | 48 项通过，含非法参数 / 目标不存在 / 用户不存在 / 越权 / 数据库写失败等失败分支；每用例带一行中文批注 |
| 提交内容 | 完成 | 独立公开仓库 + 源码 + 脚本 + 配置示例 + 用例 + 测试 + README |

**收尾说明（已完成，非遗留）**：非法参数校验在查库前，垃圾数据不入库；导出文件 `todo-practice-cases.apifox.json` 已用占位账号（`demo_apifox` / `示例密码`）重新导出，真实凭据 0 残留。

## 未完成的内容和已知问题

如实列出边界，答辩时主动讲清而不是等被问出来。

- **还没做（均为 Bonus 选做 / Docker 选学，非本轮必做）**：待办筛选、排序或分页、待办截止时间、可交互的接口文档（原文 Bonus 列出的三项，均未做）；Docker 容器化（选学，未做，已按考核提供本机启动 / 停止步骤）。
- **已知不足**：`owner`、`createdAt` 由后端 / 数据库生成，接口示例值只是占位；前端 `Date.now()` 生成 id，同一毫秒连点理论上可能重复（生产通常改数据库自增）；无 CSRF 防护与登录失败次数限制；环境变量注入适合本地跑通，真实部署还需连接池、HTTPS；`GET /todo`、`GET /todo/{id}` 等查询接口失败时返回空 body（`null`）而非 Result，Apifox 按 JSON 校验 `/whoami` 等纯文本接口会误报类型不符，接口本身正确。

## 目录结构

```text
src/main/java/com/example/demo/
  DemoApplication.java         启动类 + @MapperScan
  HelloController.java         所有接口（主体/大脑）
  Todo.java / User.java        实体
  RegisterRequest.java         注册/登录 DTO
  ChangePasswordRequest.java   修改密码 DTO
  TodoMapper.java / UserMapper.java
src/main/resources/
  application.properties       配置（密码用占位符，本地生成）
  application.example.properties 配置示例（可提交）
  static/index.html            网页遥控器
schema.sql                     建表脚本
openapi.json                   接口说明书（给 Apifox 导入）
todo-practice-cases.apifox.json Apifox 导出的接口 + 调试用例（已脱敏）
README.md                      本文件
```
