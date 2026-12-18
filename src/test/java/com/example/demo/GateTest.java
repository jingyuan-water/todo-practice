package com.example.demo;

import org.junit.jupiter.api.Test;
import jakarta.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GateTest {

    // 测什么：未登录访问 /todo 列表被门卫拦回 null；mapper 没注入，没拦就会 NPE
    @Test
    void notLoginCannotSeeTodo() {
        HelloController controller = new HelloController();

        HttpSession session = mock(HttpSession.class);     // 造一个假 session

        when(session.getAttribute("loginUser")).thenReturn(null);        // 假 session 里没有 loginUser 这张章 → 回答 null

        assertNull(controller.todo(session));        // 门卫应该拦回 null
    }
}
