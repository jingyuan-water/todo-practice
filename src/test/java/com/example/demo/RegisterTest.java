package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.mockito.ArgumentCaptor;


import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RegisterTest {
    @Mock UserMapper userMapper;
    @InjectMocks HelloController controller;

    // 测什么：注册成功，且库里存的是 BCrypt 哈希而不是明文密码
    @Test
    void registerSuccessStoresHashedPassword() {
        when(userMapper.insert(any(User.class))).thenReturn(1);
        RegisterRequest req = new RegisterRequest();
        req.setUsername("lisi");
        req.setPassword("063649");
        assertTrue(controller.register(req).isOk());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);  // 造一个抓 User 的网兜
        verify(userMapper).insert(captor.capture());                        // 验证 insert 被调用的同时，把参数抓住
        User saved = captor.getValue();                                     // 从网兜里取出那个 User
        assertEquals("lisi", saved.getUsername());
        assertNotEquals("063649", saved.getPasswordHash());
        assertTrue(BCrypt.checkpw("063649", saved.getPasswordHash()));
    }

    // 测什么：用户名重复（insert 抛异常）时返回注册失败
    @Test
    void duplicateRegisterRejected() {
        when(userMapper.insert(any(User.class))).thenThrow(new RuntimeException("Duplicate entry"));
        RegisterRequest req = new RegisterRequest();
        req.setUsername("lisi");
        req.setPassword("063649");
        assertFalse(controller.register(req).isOk());
    }

    // 测什么：用户名全是空格时注册被拒、不写库（密码是合法值，单独验证用户名这一半）
    @Test
    void blankUsernameRejected() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("   ");          // 用户名全空格
        req.setPassword("063649");       // 密码给合法值
        assertFalse(controller.register(req).isOk());
        verify(userMapper, never()).insert(any(User.class));
    }

    // 测什么：密码为空时注册被拒、不写库（用户名是合法值，单独验证密码这一半）
    @Test
    void blankPasswordRejected() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("lisi");         // 用户名给合法值
        req.setPassword("");             // 密码空
        assertFalse(controller.register(req).isOk());
        verify(userMapper, never()).insert(any(User.class));
    }

}
