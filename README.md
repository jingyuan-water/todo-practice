# demo — 带登录的待办小项目

一个 Spring Boot + MySQL + MyBatis-Plus 的练习项目：注册 / 登录 / Session 鉴权 / 待办增删改查，并配有一个原生 HTML + JS 的网页遥控器。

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

浏览器打开：<http://localhost:8080/index.html>

## 接口清单

| 方法 | 路径 | 说明 | 是否需要登录 |
|---|---|---|---|
| POST | `/register` | 注册，Body 为 `{"username":"...","password":"..."}` | 否 |
| POST | `/login` | 登录，Body 同上，成功写入 Session | 否 |
| GET | `/whoami` | 查看当前登录用户 | 否 |
| GET | `/logout` | 退出，作废整个 Session | 是 |
| GET | `/todo` | 查当前用户的待办 | 是 |
| POST | `/todo` | 新增，Body 为 `{"id":时间戳,"name":"...","done":false}` | 是 |
| PUT | `/todo` | 修改，Body 为 `{"id":...,"name":"...","done":true}` | 是 |
| DELETE | `/todo/{id}` | 删除，id 拼在 URL 路径里 | 是 |

> 前端**不传 owner**，后端从 Session 取登录名盖章；查 / 改 / 删都会校验 owner，防止越权。

## 验证清单（答辩前自己过一遍）

- 注册：新用户名 → `true`；重复用户名 → `false`（UNIQUE + try-catch）。
- 登录：正确密码 → `true` 且 `/whoami` 显示用户名；错密码 → `false`。
- 门卫：未登录访问 `/todo` → 返回空 body；登录后无数据 → `[]`。
- 新增：前端传 13 位 `Date.now()` 作 id，列是 `BIGINT`；`owner` 由后端写。
- 越权：用 A 的账号删 B 的待办 → `false`，数据还在。
- 退出：`/logout` 后旧 Cookie 再访问 `/whoami` → `未登录`。

## 答辩要点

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
  TodoMapper.java / UserMapper.java
src/main/resources/
  application.properties    配置（密码用占位符）
  static/index.html         网页遥控器
schema.sql                  建表脚本
README.md                   本文件
```
