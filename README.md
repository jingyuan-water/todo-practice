# demo — 带登录的待办小项目

一个 Spring Boot + MySQL + MyBatis-Plus 的练习项目：注册 / 登录 / Session 鉴权 / 修改密码 / 个人信息 / 待办增删改查，并配有一个原生 HTML + JS 的网页遥控器。对应 west2-online `learn-backend`「电商第一轮：数据库、TodoList 与网页登录」的考核要求。

> **关于 AI 辅助的说明（如实披露）**
>
> 本项目在开发过程中借助了 AI 助手 **WorkBuddy**，这里说明它在各环节的实际参与程度，避免模糊表述。
>
> - **依赖与项目骨架**：`pom.xml` 的依赖配置是在它的提示下逐项建立的。
> - **代码编写**：新增方法（如 `Result` 返回结构、非法参数校验、各测试类等）时，由我先提问、它给出实现方案与需要 import 的清单，我再按其提示亲手改造和敲入；其中相当一部分代码由它直接生成，我没有掩盖这一点。
> - **文档**：`README.md` 的大部分内容、以及 `openapi.json` 的接口说明，由它协助撰写整理。
> - **讲解与排查**：代码概念逐行讲解、启动 / 编译 / 编码等问题的排查，也由它协助完成。
> - **本人承担的部分**：每一处改动我都动手实现并尽力理解其原理；正常 / 边界 / 失败情况的本机验证、Apifox 接口调试、浏览器操作、重启验证，以及最终的判断和取舍，均由本人完成。
>
> 之所以逐条写清，是为了如实呈现协作过程——既说明哪些内容由 AI 生成，也说明我做了什么、理解了什么，以符合考核对 AI 使用透明的要求。

## 技术栈

- Spring Boot 3.5.0（Java 17+）
- MyBatis-Plus 3.5.19
- MySQL 8
- spring-security-crypto（BCrypt）
- 原生 HTML / JavaScript（无前端框架）
- Apifox（接口文档 + 调试 + 调试用例）
- JUnit 5 + Mockito（自动化测试）

## 启动前准备

1. **建库建表**：在项目根目录执行 `schema.sql`，或把文件内容粘进 MySQL 客户端执行。脚本会 `CREATE DATABASE todo_practice` 并建好 `todo_user`、`demo_todo` 两张表。
2. **配置数据库密码**：
   - 复制 `src/main/resources/application.example.properties` 为 `application.properties`；
   - 在 IDEA 右上角运行配置 `DemoApplication` → **Edit Configurations...** → **Environment variables** 添加：
     - Name: `TODO_DB_PASSWORD`
     - Value: 你的 MySQL root 密码（不要写进仓库）
   - 配置文件里只保留 `spring.datasource.password=${TODO_DB_PASSWORD}`。
3. **启动**：Run `DemoApplication`。改了 Java 代码要重启；只改静态页面时 Build Project 或重启让文件进入 `target/classes/static`。
4. **停止**：在 IDEA 的运行窗口点红色方块（Stop）；命令行启动则按 `Ctrl+C`。

浏览器打开：<http://localhost:8080/index.html>

> 不选做 Docker，因此按考核要求在此提供本机应用与 MySQL 的初始化、启动和停止步骤（见上）；Docker 不作为本轮通过的必要条件。

> **给运行本项目的人（重要，尤其要跑测试时）**
>
> `IntegrationTest` 是唯一一个用**真实 Spring 容器 + 真实 MySQL** 的测试，它写死用 `zhangsan` / `888888` 登录（见 `src/test/java/com/example/demo/IntegrationTest.java`）。而 `schema.sql` 只建空表、**不插入任何用户**，所以：
>
> - **空库直接运行全部测试时，这 1 个用例会失败**——库里没有 `zhangsan`，登录返回 `ok=false`，断言不通过；
> - 其余 **47 个**用例用 Mockito 假对象自行造数据，不连数据库，照常通过；
> - **想让 48 项全绿**：先启动应用，在网页（或 `POST /register`）注册用户 `zhangsan`、密码填 `888888`，再运行测试即可。
>
> 这是该集成测试对**预置数据**的明确依赖，是已知的设计取舍，不是代码缺陷；保留它是为了验证真实容器里的登录链路。若只体验网页功能、不跑测试，无需做这一步。

## 接口清单

| 方法 | 路径 | 说明 | 是否需要登录 |
|---|---|---|---|
| POST | `/register` | 注册，Body 为 `{"username":"...","password":"..."}` | 否 |
| POST | `/login` | 登录，Body 同上，成功写入 Session | 否 |
| POST | `/changePassword` | 修改密码，Body 为 `{"oldPassword":"...","newPassword":"..."}` | 是 |
| GET | `/me` | 查看个人信息（密码哈希以掩码 `******` 替代，不泄露真实 hash） | 是 |
| PUT | `/me` | 修改个人信息，Body 为 `{"nickname":"...","email":"..."}` | 是 |
| GET | `/whoami` | 查看当前登录用户 | 否 |
| GET | `/logout` | 退出，作废整个 Session | 是 |
| GET | `/todo` | 查当前用户的待办列表 | 是 |
| POST | `/todo` | 新增，Body 为 `{"id":时间戳,"name":"...","done":false,"content":"..."}` | 是 |
| PUT | `/todo` | 修改，Body 为 `{"id":...,"name":"...","done":true}` | 是 |
| GET | `/todo/{id}` | 查询单条待办详情，id 在 URL 路径里 | 是 |
| DELETE | `/todo/{id}` | 删除，id 在 URL 路径里 | 是 |

> 前端**不传 owner**，后端从 Session 取登录名盖章；查 / 改 / 删都会校验 owner，防止越权。

**统一返回结构**：除查询类接口（`GET /todo`、`GET /todo/{id}`、`GET /me`、`GET /whoami`）外，其余 8 个写接口统一返回 `Result` 对象：

```json
{ "ok": true, "msg": "注册成功" }
```

- `ok`：成败标记（前端用它判断成功失败）；
- `msg`：具体提示文字（成功如"注册成功"，失败如"用户名或密码错误""旧密码不正确""请规范输入"），页面直接显示给用户。
- 这样同一类失败能给出**不同原因**，比早期只返回 `true/false` 更明确。

## 用 Apifox 导入接口定义并调试

### 导入方式

1. 打开 Apifox → 新建项目（或进入已有项目）。
2. 项目设置 → **导入数据** → 选 **OpenAPI / Swagger**（不是 Postman、不是 cURL）。
3. 选择本地文件 `openapi.json`，导入；勾选「将 Servers 导入为环境」和「为每个接口自动生成一个调试用例」。
4. 导入后得到 `账号`(7) 和 `待办`(5) 两组共 12 个接口，环境里有 `http://localhost:8080`。
5. 每个接口调通后点右上角**「保存」**，把参数固化进调试用例（导出时才会带上调通的参数）。

一个关键坑：本项目用 **Cookie 里的 JSESSIONID** 记登录状态。Apifox 里要先调用 `/login` 成功、让工具保存下 Cookie，再调 `/todo` 才能通过门卫；换环境或重启服务后 Cookie 失效，需要重新登录。

> **OpenAPI 是什么**：一套描述接口的标准格式（以前叫 Swagger）。写一份 `openapi.json`，Apifox、Postman 等工具都能导入，接口文档和调试面板自动生成。这份文件里给每个接口写了用途、参数和示例。

### 调试用例与交付文件

把调好的接口连同调试用例一起导出，作为本轮交付物之一：

- 接口定义：`openapi.json`（可导入 Apifox / Postman）。
- 调试用例：`todo-practice-cases.apifox.json`（Apifox 格式，含 12 个接口 + 已保存的调试用例）。
- 导出时数据格式选 **Apifox**、范围选**全部**，并打开 **「导出接口调试、单接口用例」** 开关——否则导出的只是接口空壳，不带调通的参数。
- 重新导入：项目设置 → 导入数据 → 选 Apifox 格式 → 上传该文件。

> **安全约定**：提交前务必确认导出文件和本文档里的账号、密码都是**占位值**（如 `demo_user` / `your_password`），不要导出真实密码或有效登录凭据。文档示例统一用占位符，不含真实密钥。

### Apifox 调试记录（本机实测，账号密码用占位值）

| 接口 | 输入（占位） | 结果 |
|---|---|---|
| POST /register | `{"username":"demo_apifox","password":"示例密码"}` | `{"ok":true,"msg":"注册成功"}`；空参数返回 msg"请规范输入"，重复用户名返回 msg"注册失败" |
| POST /login | 同上 | `{"ok":true,"msg":"登录成功"}`，响应带 `Set-Cookie: JSESSIONID=...`；错密码 msg"用户名或密码错误" |
| GET /whoami | 无需参数 | `当前登录：demo_apifox`；退出后 `未登录` |
| POST /todo | `{"id":13位时间戳,"name":"测试待办","done":false,"content":"..."}` | `{"ok":true,"msg":"新增成功"}`，owner 由后端盖章；空格标题 msg"请规范输入" |
| GET /todo / GET /todo/{id} | id 放 Path 参数 | 返回数组 / 单条对象，owner 正确 |
| PUT /todo | 整条对象带 id 回传 | `{"ok":true,"msg":"修改成功"}`，单条详情复核三个字段全部更新 |
| DELETE /todo/{id} | id 放 Path 参数 | `{"ok":true,"msg":"删除成功"}`，再查列表变 `[]` |
| GET /me / PUT /me | `{"nickname":"...","email":"..."}` | `passwordHash` 为掩码 `"******"`（不返回真实 hash）；PUT 返回 `{"ok":true,"msg":"资料更新成功"}`，改后 GET 是新值 |
| POST /changePassword | `{"oldPassword":"...","newPassword":"..."}` | 成功 `{"ok":true,"msg":"密码修改成功"}`；旧密码错 msg"旧密码不正确"；新密码可登录、旧密码失效 |
| GET /logout | 无需参数 | `{"ok":true,"msg":"已退出登录"}`，随后 whoami 为 `未登录` |
| 越权访问：PUT /todo、DELETE /todo/{id} | 登录 `demo_apifox` 后，尝试改 / 删 `demo_other` 名下待办的 id | `{"ok":false,"msg":"待办不存在或无权修改"}` / `"待办不存在或无权删除"`，数据仍在 |

> 说明：Apifox 调试覆盖了原文点名的三类验证——**正常操作**（上表各成功流程）、**未登录访问**（退出后 `/whoami` 显示"未登录"；未登录访问受保护接口另由 JUnit 的 `GateTest`、`LogoutTest` 覆盖）、**越权访问**（上表最后一行：登录 A 后改 / 删 B 的待办被拒）。越权验证只发送请求查看结果，**不点保存**——失败性用例存进导出文件反而会成为坏用例，因此导出 json 无需重新生成。浏览器操作验证、错误提示、重启数据保留单独在下一节记录，不以单次成功响应认定功能完成。

## 功能验证

以下均为本机实测结果（浏览器 / Apifox / MySQL 客户端），示例账号密码用占位值代替。

**账号**
- 注册：新用户名 → `ok=true`/msg"注册成功"；空参数 → msg"请规范输入"；重复用户名 → `ok=false`/msg"注册失败"（UNIQUE + try-catch）。
- 登录：正确密码 → `ok=true`/msg"登录成功" 且 `/whoami` 显示用户名；错密码 → msg"用户名或密码错误"（提示笼统，不暴露用户名是否存在）。
- 修改密码：旧密码正确 → msg"密码修改成功"，随后新密码登录成功、旧密码登录失败；旧密码错误 → msg"旧密码不正确" 且不写库。查 `todo_user` 表确认 `password_hash` 是 60 位 BCrypt 哈希，不是明文。
- 个人信息：`GET /me` 返回 nickname/email，`passwordHash` 为掩码 `"******"`（真实 BCrypt 哈希不出库、不出现在响应里，前端拿不到）；`PUT /me` 返回 msg"资料更新成功"，再次 GET 是新值；未登录两个接口都拒绝。

**待办**
- 门卫：未登录访问 `/todo` → 返回空 body；登录后无数据 → `[]`。
- 新增：前端传 13 位 `Date.now()` 作 id，列是 `BIGINT`；`owner` 由后端盖章；同时带 `content`，`created_at` 由数据库默认值生成。
- 越权：用 A 的账号删 B 的待办 → `ok=false`/msg"待办不存在或无权删除"，数据还在。
- 非法参数：空标题或 id 为空的新增/修改 → `ok=false`/msg"请规范输入"，垃圾数据不入库（校验放在查库之前）。
- 退出：`/logout` 后旧 Cookie 再访问 `/whoami` → `未登录`。

**重启验证（数据保留）**

- 在浏览器和 Apifox 各完成一轮增删改查后，停止并重新启动 `DemoApplication`；
- 重新登录，之前创建的待办仍在，个人信息（昵称 / 邮箱）也保留，密码仍能用新密码登录；
- 说明数据真的落在 MySQL 的 `demo_todo` / `todo_user` 表里，不是存在内存里。

**自动化测试（JUnit 5 + Mockito）**
- `BcryptTest`：哈希正确校验（60 字符、明文不等于哈希、checkpw 正确/错误）。
- `LoginTest`：登录成功 / 密码错误 / 用户不存在（`userNotFound`：库里只有 zhangsan，却用 nonexistent 登录 → 返回 `ok=false`，并用 `verify(session, never()).setAttribute(...)` 证明没盖章；该用例也间接验证 `targetUser != null` 的短路挡住了空指针）。
- `GateTest`：未登录访问受保护接口被拦。
- `OwnerTest`：越权删除 / 查看 / 修改他人待办均被拒，且 `deleteById` / `updateById` 从未被调用。
- `ChangePasswordTest`：改密码成功（哈希真的变化）/ 旧密码错 / 未登录 / 登录了但库里查无此人（防御分支，不写库）。
- `ProfileTest`：`/me` 用掩码替代密码哈希（断言是 `******`，不是 null 也不是真实值）/ 未登录拒绝 / 改资料只改昵称邮箱（伪造字段被忽略）/ 未登录拒绝修改 / 库里查无此人时 GET 返回 null、PUT 被拒。
- `DemoApplicationTests`：Spring 上下文能正常加载。
- `IntegrationTest`：真实 `@SpringBootTest` 下登录链路，**依赖库里预置 `zhangsan` / `888888` 账号**（空库会因登录失败而红；复现步骤见「启动前准备」的提示块）。
- `RegisterTest`：注册成功（密码存的是哈希，不是明文）/ 重复注册被拒 / 用户名为空格与密码为空分别被拒（两种非法参数分开测，互不干扰）。
- `TodoCrudTest`：新增时 owner 盖章 / 查不存在的待办 / 删自己的 / 改自己的 / 查列表 / 抓住 `QueryWrapper` 证明列表查询带 owner 条件 / 删改不存在的待办被拒 / 按 id 查到自己的待办返回数据。
- `InvalidParamTest`：空格标题、id 为 null 的新增/修改均返回 `ok=false`（校验在查库之前）/ 三个写接口未登录时被拒且不写库。
- `LogoutTest`：退出后 Session 作废，再访问受保护接口被拦 / 未登录 `whoami` 返回"未登录"。
- `DbFailureTest`：六个写库接口的 insert / deleteById / updateById 返回 0 时都返回 `ok=false`（不能伪造成功）。
- 共 48 个测试方法，本机一次全量运行全部通过（`48 tests passed`）。每个测试方法上方都加了一行 `// …` 的中文小批注，说明该用例验证哪个场景；原有行内注释保持不动，本身已有方法级说明的用例不重复添加。断言用 `result.isOk()` 取成败（接口已统一返回 Result），并用 `verify(..., never())` 核对数据库未被误改（垃圾数据不入库、越权不写库），不只打印响应。

## 设计说明

- **密码不存明文**：注册时 `BCrypt.hashpw(raw, BCrypt.gensalt())`；登录时 `BCrypt.checkpw(raw, hash)`。BCrypt 哈希固定 60 字符。
- **Session 门卫**：登录成功 `session.setAttribute("loginUser", username)`；每个受保护接口先查这个属性，没有就拒绝。退出用 `session.invalidate()` 作废整个 Session。
- **owner 隔离**：新增时后端盖章 `todo.setOwner(me)`；改 / 删前 `selectById` 再比对 owner；列表用 `QueryWrapper.eq("owner", me)`。
- **分层**：`Controller` 处理请求/响应和鉴权，`Mapper` 负责 SQL 映射，实体 `Todo`/`User`（Model）承载数据，页面 `index.html`（View）负责展示——MVC 三块职责分开；Controller/Mapper 是 MVC 之外的代码分层，不等同于 MVC 本身。
- **配置外置**：数据库密码放在环境变量 `TODO_DB_PASSWORD`，`.gitignore` 忽略 `.idea`，明文不进 Git。
- **统一返回 Result**：8 个写接口返回 `{ok, msg}` 对象，成功/失败都能给出具体原因；前端用 `ok` 判断、用 `msg` 显示提示；查询类接口仍直接返回数据。这样既满足"失败返回明确结果"，又不暴露多余内部细节。
- **Hikari 懒加载**：启动时可能不连库，第一次访问接口才暴露密码错误（`Access denied`）。

## 本轮要求核对（对照 `learn-backend/docs/2-后端基础.md`）

| 考核块 | 状态 | 说明 |
|---|---|---|
| 1. 数据库 | 完成 | 自建表 + `schema.sql` 初始化 + 重启数据保留 |
| 2. TodoList | 完成 | 增删改查/列表/详情齐全；非法参数（空标题、id 为空）返回 `ok=false` + msg"请规范输入" |
| 3. 网页登录与鉴权 | 完成 | 注册/登录/退出/资料/改密码 + 未登录拦截 + owner 隔离 |
| 4. Apifox 文档与调试 | 完成 | 12 接口 + 调试用例已导出；导出文件已脱敏，只含占位账号密码；已验证正常 / 未登录 / 越权三类访问 |
| 5. Docker | 选学，未做 | 已按考核提供本机启动/停止步骤 |
| 测试与异常处理 | 完成 | 48 项通过，含非法参数/目标不存在/用户不存在/越权访问与修改/数据库写失败等失败分支；每个用例带一行中文批注说明测什么 |
| 提交内容 | 完成 | 独立公开仓库 + 源码 + 脚本 + 配置示例 + 用例 + 测试 + README |

**收尾说明（已完成，非遗留）**
- 非法参数：新增/修改待办时对空标题、非法 id 返回 `ok=false` + msg"请规范输入"，校验在查库之前，垃圾数据不入库。
- 凭据脱敏：导出文件 `todo-practice-cases.apifox.json` 已用占位账号（`demo_apifox` / `示例密码`）重新导出，真实账号密码 0 次残留；文档示例全部占位。

## 未完成的内容和已知问题

> 如实列出没做完、以及知道但不完善的地方，答辩时主动讲清边界，而不是等被问出来。

**还没做的功能**
- 找回密码：目前改密码需要知道旧密码，没有邮箱 / 短信找回流程。
- 分页和搜索：`/todo` 一次性返回当前用户全部待办，数据多了没有分页。
- Docker 容器化（选学，未做）。

**已知的不足**
- `owner`、`createdAt` 由后端/数据库生成，接口返回的示例值只是占位，不是真实数据。
- 前端 id 用 `Date.now()` 生成，同一毫秒连点两次理论上可能重复；生产环境通常改用数据库自增。
- 没有做 CSRF 防护与登录失败次数限制，属于练习项目的简化。
- 数据库密码通过环境变量注入，本地跑通即可；真实部署还需要连接池、HTTPS 等配置。
- `GET /todo`、`GET /todo/{id}` 等查询接口失败时返回空 body（`null`），而非 Result 对象；Apifox 按 JSON 校验纯文本接口（如 `/whoami`）时会提示类型不符，属文档校验规则的误报，接口本身正确。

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
todo-practice-cases.apifox.json Apifox 导出的接口 + 调试用例（已脱敏，仅占位账号）
README.md                      本文件
```
