package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCrypt;
import jakarta.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DbFailureTest {
    @Mock TodoMapper todoMapper;
    @Mock UserMapper userMapper;
    @Mock HttpSession session;
    @InjectMocks HelloController controller;

    @Test
    void addTodoFailsWhenInsertReturnsZero() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(todoMapper.insert(any(Todo.class))).thenReturn(0);
        Todo todo = new Todo(100L, "买菜", false);
        assertFalse(controller.addTodo(todo, session).isOk());
    }

    @Test
    void changePasswordFailsWhenUpdateReturnsZero() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash((BCrypt.hashpw("888888",BCrypt.gensalt())));
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(0);
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("888888");      // 旧密码必须跟 user 的哈希对得上
        req.setNewPassword("1919810");
        assertFalse(controller.changePassword(req, session).isOk());
    }


}
