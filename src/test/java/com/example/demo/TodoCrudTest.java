package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.servlet.http.HttpSession;
import org.mockito.ArgumentCaptor;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Arrays;


@ExtendWith(MockitoExtension.class)
public class TodoCrudTest {
    @Mock TodoMapper todoMapper;
    @Mock HttpSession session;
    @InjectMocks HelloController controller;

    // 测什么：新增待办时 owner 由 Session 盖章，不是前端传的
    @Test
    void addTodoStampsOwnerFromSession() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(todoMapper.insert(any(Todo.class))).thenReturn(1);
        Todo todo = new Todo(100L, "买菜", false);
        assertTrue(controller.addTodo(todo, session).isOk());
        assertEquals("zhangsan",todo.getOwner());
    }

    // 测什么：按 id 查不存在的待办返回 null
    @Test
    void getMissingTodoReturnsNull() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo result = controller.getTodo(999L, session);
        assertNull(result);
    }

    // 测什么：删除自己的待办成功
    @Test
    void deleteOwnTodoSucceeds() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo todo = new Todo(100L,"买菜",false);
        todo.setOwner("zhangsan");
        when(todoMapper.selectById(100L)).thenReturn(todo);
        when(todoMapper.deleteById(100L)).thenReturn(1);
        assertTrue(controller.deleteTodo(100L, session).isOk());
    }

    // 测什么：修改自己的待办成功，且 owner 保持为当前用户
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

    // 测什么：列表接口只返回当前用户的数据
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

    // 测什么：抓住传给 selectList 的 QueryWrapper，证明查询带上了 owner 条件
    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void listQueryFiltersByOwner() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        when(todoMapper.selectList(any())).thenReturn(List.of());
        controller.todo(session);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(todoMapper).selectList(captor.capture());
        assertTrue(captor.getValue().getSqlSegment().contains("owner"));
    }

    // 测什么：删除不存在的待办被拒，且不调用 deleteById
    @Test
    void deleteMissingTodoRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        assertFalse(controller.deleteTodo(999L, session).isOk());
        verify(todoMapper, never()).deleteById(999L);   // Long 只能匹配 Serializable 那个重载

    }

    // 测什么：修改不存在的待办被拒，且不写库
    @Test
    void updateMissingTodoRejected() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo body = new Todo(999L, "标题", false);
        assertFalse(controller.updateTodo(body, session).isOk());
        verify(todoMapper, never()).updateById(any(Todo.class));
    }

    // 测什么：按 id 查到自己的待办时返回该条数据
    @Test
    void getOwnTodoReturnsIt() {
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");
        Todo t = new Todo(100L, "买菜", false);
        t.setOwner("zhangsan");
        when(todoMapper.selectById(100L)).thenReturn(t);
        Todo result = controller.getTodo(100L, session);
        assertEquals("买菜", result.getName());
        assertEquals("zhangsan", result.getOwner());
    }


}
