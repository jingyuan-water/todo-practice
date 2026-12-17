package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;

public class LogoutTest {
    @Test
    void logoutThenCannotAccessProtectedApi() {
        MockHttpSession session = new MockHttpSession();   // 真行为的假 session
        HelloController controller = new HelloController();

        session.setAttribute("loginUser", "zhangsan");
        assertEquals("当前登录：zhangsan",controller.whoami(session));
        assertTrue(controller.logout(session).isOk());
        assertThrows(IllegalStateException.class, () -> session.getAttribute("loginUser"));

        MockHttpSession afterLogout = new MockHttpSession();           // 退出后浏览器带的是全新的空 session，门卫应该拦回
        assertNull(afterLogout.getAttribute("loginUser"));
        assertNull(controller.todo(afterLogout));
    }

}
