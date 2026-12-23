package com.example.demo;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class JwtUtilTest {
    private final JwtUtil util = new JwtUtil();

    private void useTestKey() {
        util.setSecretForTest("test-secret-key-at-least-32-bytes-long-123456");
    }

    @Test
    void accessTokenCarriesUserTypeAndVersion() {
        useTestKey();
        String token = util.generateAccess("zhangsan", 0L);
        assertEquals("zhangsan", util.username(token));
        assertEquals("access", util.type(token));
        assertEquals(0L, util.version(token));
    }

    @Test
    void refreshTokenHasRefreshType() {
        useTestKey();
        assertEquals("refresh", util.type(util.generateRefresh("zhangsan", 0L)));
    }

    @Test
    void expiredTokenRejected() {
        useTestKey();
        String expired = util.generate("zhangsan", "access", 0L, -1000L);
        assertThrows(RuntimeException.class, () -> util.parse(expired));
    }

    @Test
    void tamperedTokenRejected() {
        useTestKey();
        String token = util.generateAccess("zhangsan", 0L);
        String[] parts = token.split("\\.");
        char c = parts[1].charAt(5);
        String replacement = String.valueOf(c == 'A' ? 'B' : 'A');
        String tampered = parts[0] + "." + parts[1].substring(0, 5) + replacement
                + parts[1].substring(6) + "." + parts[2];
        assertThrows(RuntimeException.class, () -> util.parse(tampered));
    }

}
