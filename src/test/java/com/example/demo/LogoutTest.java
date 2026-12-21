package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;

public class LogoutTest {
    //退出后原 Session 作废，新的空 Session 访问 /todo 被门卫拦回
    @Test
    void logoutThenCannotAccessProtectedApi() {
        MockHttpSession session = new MockHttpSession();   // 真行为的假 session
        AuthController controller = new AuthController();   // 管 whoami / logout
        TodoController todoController = new TodoController();        // 管 todo


        session.setAttribute("loginUser", "zhangsan");
        assertEquals("当前登录：zhangsan",controller.whoami(session));
        assertTrue(controller.logout(session).isOk());
        assertThrows(IllegalStateException.class, () -> session.getAttribute("loginUser"));

        MockHttpSession afterLogout = new MockHttpSession();           // 退出后浏览器带的是全新的空 session，门卫应该拦回
        assertNull(afterLogout.getAttribute("loginUser"));
        assertNull(todoController.todo(afterLogout));
    }

    //未登录访问 whoami 返回"未登录"，不泄露用户
    @Test
    void whoamiWithoutLoginSaysNotLogin() {
        MockHttpSession session = new MockHttpSession();
        AuthController controller = new AuthController();
        assertEquals("未登录", controller.whoami(session));
    }

}
