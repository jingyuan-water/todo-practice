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
public class InvalidParamTest {
    @Mock TodoMapper todoMapper;
    @Mock HttpSession session;
    @InjectMocks HelloController controller;

    // 测什么：标题全是空格的新增被拒，垃圾数据不入库
    @Test
    void addTodoWithBlankNameRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L, "   ", false);      // 标题全是空格
        assertFalse(controller.addTodo(todo, session).isOk());
        verify(todoMapper, never()).insert(any(Todo.class));   // 垃圾数据没入库
    }

    // 测什么：id 为 null 的新增被拒，不写库
    @Test
    void addTodoWithNullIdRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L, "有效标题", false);
        todo.setId(null);                                // 把 id 改成 null
        assertFalse(controller.addTodo(todo, session).isOk());
        verify(todoMapper, never()).insert(any(Todo.class));
    }

    // 测什么：id 为 null 的修改在查库前就被拦，不会带着 null id 查库
    @Test
    void updateTodoWithNullIdRejectedBeforeQuery() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo body = new Todo(100L, "有效标题", true);
        body.setId(null);
        assertFalse(controller.updateTodo(body, session).isOk());
        verify(todoMapper, never()).selectById(any());         // 校验在查库前，所以根本没查
    }

    // 测什么：标题全空格的修改在查库前就被拦
    @Test
    void updateTodoWithBlankNameRejectedBeforeQuery() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo body = new Todo(100L, "   ", true);   // id 合法，标题全空格
        assertFalse(controller.updateTodo(body, session).isOk());
        verify(todoMapper, never()).selectById(any()); // 校验在查库前
    }

    // 测什么：未登录新增被拒，且不写库
    @Test
    void addTodoWithoutLoginRejected() {
        Todo todo = new Todo(100L, "买菜", false);
        assertFalse(controller.addTodo(todo, session).isOk());
        verify(todoMapper, never()).insert(any(Todo.class));
    }

    // 测什么：未登录删除被拒，且不调用 deleteById
    @Test
    void deleteTodoWithoutLoginRejected() {
        assertFalse(controller.deleteTodo(100L, session).isOk());
        verify(todoMapper, never()).deleteById(100L);   // 用具体 Long，避开重载歧义
    }

    // 测什么：未登录修改被拒，且不写库
    @Test
    void updateTodoWithoutLoginRejected() {
        Todo body = new Todo(100L, "新标题", true);
        assertFalse(controller.updateTodo(body, session).isOk());
        verify(todoMapper, never()).updateById(any(Todo.class));
    }


}
