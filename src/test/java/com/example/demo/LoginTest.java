package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.servlet.http.HttpSession;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.springframework.security.crypto.bcrypt.BCrypt;

@ExtendWith(MockitoExtension.class)
class LoginTest {

    @Mock
    UserMapper userMapper;

    @Mock
    HttpSession session;

    @InjectMocks
    HelloController controller;

    @Test
    void correctPassword() {
        User u = new User();
        u.setUsername("zhangsan");
        u.setPasswordHash(BCrypt.hashpw("888888", BCrypt.gensalt()));
        when(userMapper.selectList(null)).thenReturn(List.of(u));

        RegisterRequest req = new RegisterRequest();
        req.setUsername("zhangsan");
        req.setPassword("888888");

        assertTrue(controller.login(req, session).isOk());
    }

    @Test
    void wrongPassword() {
        User u = new User();
        u.setUsername("zhangsan");
        u.setPasswordHash(BCrypt.hashpw("888888", BCrypt.gensalt()));
        when(userMapper.selectList(null)).thenReturn(List.of(u));

        RegisterRequest req = new RegisterRequest();
        req.setUsername("zhangsan");
        req.setPassword("1919810");

        assertFalse(controller.login(req, session).isOk());
    }
}
