package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChangePasswordTest {
    @Mock UserMapper userMapper;
    @Mock HttpSession session;
    @InjectMocks HelloController controller;

    @Test
    void correctOldPasswordChangesHash() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash(BCrypt.hashpw("888888", BCrypt.gensalt()));
        String oldHash = user.getPasswordHash();
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(1);
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("888888");
        req.setNewPassword("1919810");
        assertTrue(controller.changePassword(req, session).isOk());
        assertNotEquals(oldHash, user.getPasswordHash());
        assertTrue(BCrypt.checkpw("1919810", user.getPasswordHash()));
    }
    @Test
    void wrongOldPasswordRejected() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash(BCrypt.hashpw("888888", BCrypt.gensalt()));
        when(userMapper.selectOne(any())).thenReturn(user);
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("31415926");
        req.setNewPassword("1919810");
        assertFalse(controller.changePassword(req, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));  // 旧密码错，不去调用真实的库
    }
    @Test
    void notLoginCannotChangePassword() {
        ChangePasswordRequest req = new ChangePasswordRequest();
        assertFalse(controller.changePassword(req, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));
    }

}
