package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.*;

class BcryptTest {

    @Test
    void hashAndCheck() {
        String raw = "888888";
        String hash = BCrypt.hashpw(raw, BCrypt.gensalt());

        assertEquals(60, hash.length());            //  hash 固定 60 字符

        assertNotEquals(raw, hash);         // 库里不能出现明文

        assertTrue(BCrypt.checkpw(raw, hash));        // 正确密码 -> true

        assertFalse(BCrypt.checkpw("1919810", hash));           // 错密码 -> false
    }
}
