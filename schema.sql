-- 数据库初始化脚本：todo_practice
-- 执行方式：mysql -u root -p < schema.sql
-- 或在 MySQL 客户端里粘贴执行。

CREATE DATABASE IF NOT EXISTS todo_practice
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE todo_practice;

-- 用户表：id 交给数据库自增（雪花 id 19 位塞不进 int）
CREATE TABLE IF NOT EXISTS todo_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(60)  NOT NULL,
  nickname      VARCHAR(50)  DEFAULT NULL,
  email         VARCHAR(100) DEFAULT NULL,
  token_version BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
  UNIQUE KEY uk_todo_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 待办表：id 由前端 Date.now() 生成（13 位），所以必须是 BIGINT
CREATE TABLE IF NOT EXISTS demo_todo (
  id    BIGINT       NOT NULL,
  title VARCHAR(255) NOT NULL,
  content VARCHAR(1000) NOT NULL DEFAULT '',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  done  TINYINT(1)   NOT NULL DEFAULT 0,
  owner VARCHAR(50)  DEFAULT NULL,
  PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 说明：
-- 1. password_hash 固定 60 字符（BCrypt），不要手动改短或带空格。
-- 2. owner 为 NULL 的历史数据是“无主待办”，登录后按 owner 隔离看不到。
