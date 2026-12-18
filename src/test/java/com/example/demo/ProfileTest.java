package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProfileTest {
    @Mock UserMapper userMapper;
    @Mock HttpSession session;
    @InjectMocks HelloController controller;

    // 测什么：GET /me 返回昵称邮箱，且 passwordHash 被掩码替换
    @Test
    void meReturnsProfileWithoutPasswordHash() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setNickname("金金");
        user.setEmail("jin@example.com");
        user.setPasswordHash("hashed_value_123");
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(userMapper.selectOne(any())).thenReturn(user);
        User result = controller.me(session);
        assertEquals("金金", result.getNickname());   // 证明资料查到了
        assertEquals("******", result.getPasswordHash());   // 关键：哈希被掩码替代
    }

    // 测什么：未登录 GET /me 返回 null，且根本没查库
    @Test
    void meWithoutLoginReturnsNull() {
        User result = controller.me(session); // session 不打桩 → getAttribute 默认返回 null（未登录）
        assertNull(result);
        verify(userMapper, never()).selectOne(any());   //证明成功拦截了
    }

    // 测什么：PUT /me 只改昵称和邮箱，伪造的用户名和密码哈希被忽略
    @Test
    void updateMeOnlyChangesNicknameAndEmail() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash("old_hash");
        user.setNickname("旧昵称");

        User body = new User(); // 前端传来的 body：带新值 + 伪造字段
        body.setNickname("金金");
        body.setEmail("jin@example.com");
        body.setUsername("hacker");       // 伪造：想改别人的用户名
        body.setPasswordHash("hacked");   // 伪造：想换掉密码哈希

        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(1);
        assertTrue(controller.updateMe(body, session).isOk());
        assertEquals("金金", user.getNickname());
        assertEquals("jin@example.com", user.getEmail());
        assertEquals("zhangsan", user.getUsername());
        assertEquals("old_hash", user.getPasswordHash());
    }

    // 测什么：未登录 PUT /me 被拒，且不写库
    @Test
    void updateMeWithoutLoginRejected() {
        User body = new User();
        body.setNickname("钱钱");
        body.setEmail("qian@example.com");
        body.setUsername("hacker");
        body.setPasswordHash("hacked");
        assertFalse(controller.updateMe(body, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));
    }

    // 测什么：登录了但库里查无此人时，GET /me 返回 null
    @Test
    void meWithoutDbUserReturnsNull() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(userMapper.selectOne(any())).thenReturn(null);
        assertNull(controller.me(session));
    }

    // 测什么：库里查无此人时，PUT /me 被拒且不写库
    @Test
    void updateMeWithoutDbUserRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(userMapper.selectOne(any())).thenReturn(null);
        User body = new User();
        body.setNickname("金金");
        assertFalse(controller.updateMe(body, session).isOk());
        verify(userMapper, never()).updateById(any(User.class));
    }

}
