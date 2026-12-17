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

    @Test
    void registerSuccessStoresHashedPassword() {
        when(userMapper.insert(any(User.class))).thenReturn(1);
        RegisterRequest req = new RegisterRequest();
        req.setUsername("lisi");
        req.setPassword("888888");
        assertTrue(controller.register(req).isOk());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);  // 造一个抓 User 的网兜
        verify(userMapper).insert(captor.capture());                        // 验证 insert 被调用的同时，把参数抓住
        User saved = captor.getValue();                                     // 从网兜里取出那个 User
        assertEquals("lisi", saved.getUsername());
        assertNotEquals("888888", saved.getPasswordHash());
        assertTrue(BCrypt.checkpw("888888", saved.getPasswordHash()));
    }

    @Test
    void duplicateRegisterRejected() {
        when(userMapper.insert(any(User.class))).thenThrow(new RuntimeException("Duplicate entry"));
        RegisterRequest req = new RegisterRequest();
        req.setUsername("lisi");
        req.setPassword("888888");
        assertFalse(controller.register(req).isOk());
    }

}
