package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.*;

class BcryptTest {

    // 测什么：BCrypt 哈希固定 60 字符、不是明文，正确密码和错误密码都能被 checkpw 分辨
    @Test
    void hashAndCheck() {
        String raw = "063649";
        String hash = BCrypt.hashpw(raw, BCrypt.gensalt());

        assertEquals(60, hash.length());            //  hash 固定 60 字符

        assertNotEquals(raw, hash);         // 库里不能出现明文

        assertTrue(BCrypt.checkpw(raw, hash));        // 正确密码 -> true

        assertFalse(BCrypt.checkpw("4195727", hash));           // 错密码 -> false
    }
}
