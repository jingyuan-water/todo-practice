package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class IntegrationTest {

    @Autowired
    HelloController controller;

    // 测什么：真实 Spring 环境下登录成功，Session 盖章后 whoami 显示用户名
    @Test
    void realLoginWorks() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("zhangsan");
        req.setPassword("063649");

        MockHttpSession session = new MockHttpSession();

        assertTrue(controller.login(req, session).isOk());
        assertEquals("当前登录：zhangsan", controller.whoami(session));
    }
}
