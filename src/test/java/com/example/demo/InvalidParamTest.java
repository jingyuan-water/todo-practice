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

    @Test
    void addTodoWithBlankNameRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L, "   ", false);      // 标题全是空格
        assertFalse(controller.addTodo(todo, session).isOk());
        verify(todoMapper, never()).insert(any(Todo.class));   // 垃圾数据没入库
    }

    @Test
    void addTodoWithNullIdRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L, "有效标题", false);
        todo.setId(null);                                // 把 id 改成 null
        assertFalse(controller.addTodo(todo, session).isOk());
        verify(todoMapper, never()).insert(any(Todo.class));
    }

    @Test
    void updateTodoWithNullIdRejectedBeforeQuery() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo body = new Todo(100L, "有效标题", true);
        body.setId(null);
        assertFalse(controller.updateTodo(body, session).isOk());
        verify(todoMapper, never()).selectById(any());         // 校验在查库前，所以根本没查
    }
}
