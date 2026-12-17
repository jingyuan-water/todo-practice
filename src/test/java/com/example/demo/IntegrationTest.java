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

    @Test
    void realLoginWorks() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("zhangsan");
        req.setPassword("888888");

        MockHttpSession session = new MockHttpSession();

        assertTrue(controller.login(req, session).isOk());
        assertEquals("当前登录：zhangsan", controller.whoami(session));
    }
}
