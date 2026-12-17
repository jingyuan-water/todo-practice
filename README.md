# demo — 带登录的待办小项目

一个 Spring Boot + MySQL + MyBatis-Plus 的练习项目：注册 / 登录 / Session 鉴权 / 修改密码 / 个人信息 / 待办增删改查，并配有一个原生 HTML + JS 的网页遥控器。

## 技术栈

- Spring Boot 3.5.0（Java 17+）
- MyBatis-Plus 3.5.19
- MySQL 8
- spring-security-crypto（BCrypt）
- 原生 HTML / JavaScript（无前端框架）

## 启动前准备

1. **建库建表**：在项目根目录执行 `schema.sql`，或把文件内容粘进 MySQL 客户端执行。
2. **配置数据库密码**：
   - 复制 `src/main/resources/application.example.properties` 为 `application.properties`；
   - 在 IDEA 右上角运行配置 `DemoApplication` → **Edit Configurations...** → **Environment variables** 添加：
     - Name: `TODO_DB_PASSWORD`
     - Value: 你的 MySQL root 密码（不要写进仓库）
   - 配置文件里只保留 `spring.datasource.password=${TODO_DB_PASSWORD}`。
3. **启动**：Run `DemoApplication`。改了 Java 代码要重启；只改静态页面时 Build Project 或重启让文件进入 `target/classes/static`。
4. **停止**：在 IDEA 的运行窗口点红色方块（Stop）；命令行启动则按 `Ctrl+C`。

浏览器打开：<http://localhost:8080/index.html>

## 接口清单

| 方法 | 路径 | 说明 | 是否需要登录 |
|---|---|---|---|
| POST | `/register` | 注册，Body 为 `{"username":"...","password":"..."}` | 否 |
| POST | `/login` | 登录，Body 同上，成功写入 Session | 否 |
| POST | `/changePassword` | 修改密码，Body 为 `{"oldPassword":"...","newPassword":"..."}` | 是 |
| GET | `/me` | 查看个人信息（密码哈希抹成 null） | 是 |
| PUT | `/me` | 修改个人信息，Body 为 `{"nickname":"...","email":"..."}` | 是 |
| GET | `/whoami` | 查看当前登录用户 | 否 |
| GET | `/logout` | 退出，作废整个 Session | 是 |
| GET | `/todo` | 查当前用户的待办 | 是 |
| POST | `/todo` | 新增，Body 为 `{"id":时间戳,"name":"...","done":false}` | 是 |
| PUT | `/todo` | 修改，Body 为 `{"id":...,"name":"...","done":true}` | 是 |
| DELETE | `/todo/{id}` | 删除，id 拼在 URL 路径里 | 是 |

> 前端**不传 owner**，后端从 Session 取登录名盖章；查 / 改 / 删都会校验 owner，防止越权。

## 用 Apifox 调试接口（OpenAPI 导入）

我不想每次都手敲请求，所以用 Apifox 来调接口。项目根目录的 `openapi.json` 就是给工具导入用的接口说明书，导入步骤：

1. 打开 Apifox → 新建项目（或进入已有项目）。
2. 项目设置 → **导入数据** → 选 **OpenAPI / Swagger**（不是 Postman、不是 cURL）。
3. 选择本地文件 `openapi.json`，导入。
4. 导入后所有接口自动列出来，点开某个接口填好参数就能直接「发送」测试。

一个容易踩的坑：本项目用 **Cookie 里的 JSESSIONID** 记登录状态。Apifox 里要先调用 `/login` 成功、让工具保存下 Cookie，再调 `/todo` 才能通过门卫；换环境或重启服务后 Cookie 失效，需要重新登录。

> **OpenAPI 是什么**：一套描述接口的标准格式（以前叫 Swagger）。写一份 `openapi.json`，Apifox、Postman 等工具都能导入，接口文档和调试面板自动生成——不用我手写成千上万字。这份文件里我给每个接口写了用途、参数和示例。

## 功能验证

以下均为本机实测结果（Apifox / 浏览器 / MySQL 客户端），示例账号密码用占位值代替。

**账号**
- 注册：新用户名 → `true`；重复用户名 → `false`（UNIQUE + try-catch）。
- 登录：正确密码 → `true` 且 `/whoami` 显示用户名；错密码 → `false`。
- 修改密码：旧密码正确 → `true`，随后新密码登录成功、旧密码登录失败；旧密码错误 → `false` 且不写库。查 `todo_user` 表确认 `password_hash` 是 60 位 BCrypt 哈希，不是明文。
- 个人信息：`GET /me` 返回 nickname/email，`passwordHash` 为 `null`；`PUT /me` 后再次 GET 是新值；未登录两个接口都拒绝。

**待办**
- 门卫：未登录访问 `/todo` → 返回空 body；登录后无数据 → `[]`。
- 新增：前端传 13 位 `Date.now()` 作 id，列是 `BIGINT`；`owner` 由后端盖章；同时带 `content`，`created_at` 由数据库默认值生成。
- 越权：用 A 的账号删 B 的待办 → `false`，数据还在。
- 退出：`/logout` 后旧 Cookie 再访问 `/whoami` → `未登录`。

**重启验证（数据保留）**

- 在浏览器和 Apifox 各完成一轮增删改查后，停止并重新启动 `DemoApplication`；
- 重新登录，之前创建的待办仍在，个人信息（昵称 / 邮箱）也保留，密码仍能用新密码登录；
- 说明数据真的落在 MySQL 的 `demo_todo` / `todo_user` 表里，不是存在内存里。

**自动化测试（JUnit 5 + Mockito）**
- `BcryptTest`：哈希正确校验。
- `LoginTest`：登录成功 / 密码错误。
- `GateTest`：未登录访问受保护接口被拦。
- `OwnerTest`：越权删除被拒。
- `ChangePasswordTest`：改密码成功（哈希真的变化）/ 旧密码错 / 未登录。
- `ProfileTest`：`/me` 抹掉密码哈希 / 未登录拒绝 / 改资料只改昵称邮箱 / 未登录拒绝修改。
- `DemoApplicationTests`：Spring 上下文能正常加载。
- `IntegrationTest`：真实 `@SpringBootTest` 下登录链路。
- `RegisterTest`：注册成功（密码存的是哈希，不是明文）/ 重复注册被拒。
- `TodoCrudTest`：新增时 owner 盖章 / 查不存在的待办 / 删自己的 / 改自己的 / 查列表。
- `LogoutTest`：退出后 Session 作废，再访问受保护接口被拦。
- `DbFailureTest`：数据库 insert 失败返回 false / updateById 失败返回 false（不能伪造成功）。
- 共 24 个测试方法，本机一次全量运行全部通过（`24 tests passed`）。断言"结果 + 数据库未被误改"，不只打印响应。

## 设计说明

- **密码不存明文**：注册时 `BCrypt.hashpw(raw, BCrypt.gensalt())`；登录时 `BCrypt.checkpw(raw, hash)`。BCrypt 哈希固定 60 字符。
- **Session 门卫**：登录成功 `session.setAttribute("loginUser", username)`；每个待办接口先查这个属性，没有就拒绝。
- **owner 隔离**：新增时后端盖章 `todo.setOwner(me)`；改 / 删前 `selectById` 再比对 owner。
- **配置外置**：数据库密码放在环境变量 `TODO_DB_PASSWORD`，`.gitignore` 忽略 `.idea`，明文不进 Git。
- **Hikari 懒加载**：启动时可能不连库，第一次访问接口才暴露密码错误（`Access denied`）。

## 目录结构

```text
src/main/java/com/example/demo/
  DemoApplication.java      启动类 + @MapperScan
  HelloController.java      所有接口（主体/大脑）
  Todo.java / User.java     实体
  RegisterRequest.java      注册/登录 DTO
  ChangePasswordRequest.java 修改密码 DTO
  TodoMapper.java / UserMapper.java
src/main/resources/
  application.properties    配置（密码用占位符）
  static/index.html         网页遥控器
schema.sql                  建表脚本
openapi.json                API 说明书（给 Apifox 等工具导入用）
README.md                   本文件
```

## 未完成的内容和已知问题

> 说明：这块我把自己没做完的、以及知道但不完善的地方如实列出来。答辩时我打算主动讲清楚边界，而不是等被问出来。

**还没做的功能**

- 找回密码：目前改密码需要知道旧密码，没有邮箱 / 短信找回流程。
- 分页和搜索：`/todo` 是一次性返回当前用户全部待办，数据多了没有分页。

> 修改密码和个人信息（昵称、邮箱）已经实现，不在未完成清单里。

**已知的不足**

- `owner`、`createdAt` 由后端/数据库生成，接口返回的示例值只是占位，不是真实数据。
- 前端 id 用 `Date.now()` 生成，如果同一毫秒连点两次新增，理论上可能重复；生产环境通常改用数据库自增。
- 没有做 CSRF 防护与登录失败次数限制，属于练习项目的简化。
- 数据库密码通过环境变量注入，本地跑通即可；真实部署还需要连接池、HTTPS 等配置。
