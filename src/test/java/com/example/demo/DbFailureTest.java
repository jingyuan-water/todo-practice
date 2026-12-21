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
    @InjectMocks AuthController authController;      // register
    @InjectMocks UserController userController;      // changePassword / updateMe
    @InjectMocks TodoController todoController;      // addTodo / deleteTodo / updateTodo


    //insert 返回 0 时新增失败，不谎报成功
    @Test
    void addTodoFailsWhenInsertReturnsZero() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(todoMapper.insert(any(Todo.class))).thenReturn(0);
        Todo todo = new Todo(100L, "买菜", false);
        assertFalse(todoController.addTodo(todo, session).isOk());
    }

    //改密码时 updateById 返回 0 也返回失败，旧密码要对得上哈希才能走到这步
    @Test
    void changePasswordFailsWhenUpdateReturnsZero() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        User user = new User();
        user.setUsername("zhangsan");
        user.setPasswordHash((BCrypt.hashpw("063649",BCrypt.gensalt())));
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(0);
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setOldPassword("063649");      // 旧密码必须跟 user 的哈希对得上
        req.setNewPassword("4195727");
        assertFalse(userController.changePassword(req, session).isOk());
    }

    //deleteById 返回 0 时删除失败，不返回 ok
    @Test
    void deleteTodoFailsWhenDeleteReturnsZero() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo t = new Todo(100L, "买菜", false);
        t.setOwner("zhangsan");
        when(todoMapper.selectById(100L)).thenReturn(t);
        when(todoMapper.deleteById(100L)).thenReturn(0);
        assertFalse(todoController.deleteTodo(100L, session).isOk());
    }

    //updateById 返回 0 时修改失败，不返回 ok
    @Test
    void updateTodoFailsWhenUpdateReturnsZero() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo old = new Todo(100L, "旧的", false);
        old.setOwner("zhangsan");
        when(todoMapper.selectById(100L)).thenReturn(old);
        when(todoMapper.updateById(any(Todo.class))).thenReturn(0);
        Todo body = new Todo(100L, "新的", true);
        assertFalse(todoController.updateTodo(body, session).isOk());
    }

    //注册时 insert 返回 0 返回"注册失败"
    @Test
    void registerFailsWhenInsertReturnsZero() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("lisi");
        req.setPassword("063649");
        when(userMapper.insert(any(User.class))).thenReturn(0);
        assertFalse(authController.register(req).isOk());
    }

    //改资料时 updateById 返回 0 返回"更新失败"
    @Test
    void updateMeFailsWhenUpdateReturnsZero() {
        User user = new User();
        user.setUsername("zhangsan");
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(0);
        User body = new User();
        body.setNickname("金金");
        assertFalse(userController.updateMe(body, session).isOk());
    }

}
