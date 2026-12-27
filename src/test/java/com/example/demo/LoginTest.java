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

    @Mock
    JwtUtil jwtUtil;

    @InjectMocks
    AuthController controller;

    //用户名密码都正确时登录成功
    @Test
    void correctPassword() {
        User u = new User();
        u.setUsername("zhangsan");
        u.setPasswordHash(BCrypt.hashpw("063649", BCrypt.gensalt()));
        u.setTokenVersion(0L);
        when(userMapper.selectList(null)).thenReturn(List.of(u));

        RegisterRequest req = new RegisterRequest();
        req.setUsername("zhangsan");
        req.setPassword("063649");

        assertTrue(controller.login(req, session).isOk());
    }

    //用户名对但密码错时登录失败
    @Test
    void wrongPassword() {
        User u = new User();
        u.setUsername("zhangsan");
        u.setPasswordHash(BCrypt.hashpw("063649", BCrypt.gensalt()));
        when(userMapper.selectList(null)).thenReturn(List.of(u));

        RegisterRequest req = new RegisterRequest();
        req.setUsername("zhangsan");
        req.setPassword("4195727");

        assertFalse(controller.login(req, session).isOk());
    }

    //用户根本不存在时登录失败，且不给 Session 盖章
    @Test
    void userNotFound() {
        User u = new User();
        u.setUsername("zhangsan");
        u.setPasswordHash(BCrypt.hashpw("063649", BCrypt.gensalt()));
        when(userMapper.selectList(null)).thenReturn(List.of(u));   // 数据库里只有 zhangsan

        RegisterRequest req = new RegisterRequest();
        req.setUsername("nonexistent");                              // 请求一个根本不存在的用户名
        req.setPassword("063649");

        assertFalse(controller.login(req, session).isOk());          // 登录失败
        verify(session, never()).setAttribute(eq("loginUser"), any()); // 且没有盖章
    }

}
