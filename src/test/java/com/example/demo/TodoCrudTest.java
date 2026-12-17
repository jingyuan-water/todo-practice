package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Arrays;


@ExtendWith(MockitoExtension.class)
public class TodoCrudTest {
    @Mock TodoMapper todoMapper;
    @Mock HttpSession session;
    @InjectMocks HelloController controller;

    @Test
    void addTodoStampsOwnerFromSession() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(todoMapper.insert(any(Todo.class))).thenReturn(1);
        Todo todo = new Todo(100L, "买菜", false);
        assertTrue(controller.addTodo(todo, session).isOk());
        assertEquals("zhangsan",todo.getOwner());
    }

    @Test
    void getMissingTodoReturnsNull() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo result = controller.getTodo(999L, session);
        assertNull(result);
    }

    @Test
    void deleteOwnTodoSucceeds() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L,"买菜",false);
        todo.setOwner("zhangsan");
        when(todoMapper.selectById(100L)).thenReturn(todo);
        when(todoMapper.deleteById(100L)).thenReturn(1);
        assertTrue(controller.deleteTodo(100L, session).isOk());
    }

    @Test
    void updateOwnTodoSucceeds() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L,"旧的待办",false);
        todo.setOwner("zhangsan");
        when(todoMapper.selectById(100L)).thenReturn(todo);
        when(todoMapper.updateById(any(Todo.class))).thenReturn(1);
        Todo body = new Todo(100L,"新的待办",true);
        assertTrue(controller.updateTodo(body, session).isOk());
        assertEquals("zhangsan", body.getOwner());
    }

    @Test
    void todoReturnsOnlyMyList() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo t = new Todo(100L, "买菜", false);
        t.setOwner("zhangsan");
        List<Todo> list = Arrays.asList(t);
        when(todoMapper.selectList(any())).thenReturn(list);
        List<Todo> result = controller.todo(session);
        assertEquals(1, result.size());
        assertEquals("买菜", result.get(0).getName());
    }




}
