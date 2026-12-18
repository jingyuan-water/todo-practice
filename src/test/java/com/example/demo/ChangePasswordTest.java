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

    // 测什么：旧密码正确时改密码成功，哈希真的变了且新密码能通过 checkpw
    @Test
    void correctOldPasswordChangesHash() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash(BCrypt.hashpw("063649", BCrypt.gensalt()));
        String oldHash = user.getPasswordHash();
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(1);
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("063649");
        req.setNewPassword("4195727");
        assertTrue(controller.changePassword(req, session).isOk());
        assertNotEquals(oldHash, user.getPasswordHash());
        assertTrue(BCrypt.checkpw("4195727", user.getPasswordHash()));
    }
    // 测什么：旧密码错误时改密码被拒，且不调用 updateById 写库
    @Test
    void wrongOldPasswordRejected() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash(BCrypt.hashpw("063649", BCrypt.gensalt()));
        when(userMapper.selectOne(any())).thenReturn(user);
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("31415926");
        req.setNewPassword("4195727");
        assertFalse(controller.changePassword(req, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));  // 旧密码错，不去调用真实的库
    }
    // 测什么：没登录就改密码被拒，且不写库
    @Test
    void notLoginCannotChangePassword() {
        ChangePasswordRequest req = new ChangePasswordRequest();
        assertFalse(controller.changePassword(req, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void changePasswordWithoutDbUserRejected() {    //这种情况在正常操作里基本走不到，但以防万一还是测一下，算是防御性的分支
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(userMapper.selectOne(any())).thenReturn(null);   // 登录了，但库里没这个人
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("063649");
        req.setNewPassword("4195727");
        assertFalse(controller.changePassword(req, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));
    }


}
