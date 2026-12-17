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
class OwnerTest {

    @Mock
    TodoMapper todoMapper;

    @Mock
    HttpSession session;

    @InjectMocks
    HelloController controller;

    @Test
    void cannotDeleteOthersTodo() {
        Todo t = new Todo(999L,"别人的待办",false);
        t.setOwner("lisi");            // 这条待办是李四的
        when(todoMapper.selectById(999L)).thenReturn(t);


        when(session.getAttribute("loginUser")).thenReturn("zhangsan"); // 当前登录是张三

        boolean result = controller.deleteTodo(999L, session).isOk();

        assertFalse(result);
        verify(todoMapper, never()).deleteById(999L);
    }

    @Test
    void cannotSeeOthersTodo() {
        Todo t = new Todo(999L, "别人的待办", false);
        t.setOwner("lisi");                                    // 这条是李四的
        when(todoMapper.selectById(999L)).thenReturn(t);
        when(session.getAttribute("loginUser")).thenReturn("zhangsan"); // 当前登录张三

        assertNull(controller.getTodo(999L, session));        // 查不到，返回 null
    }

    @Test
    void cannotUpdateOthersTodo() {
        Todo t = new Todo(999L, "别人的待办", false);
        t.setOwner("lisi");                                    // 旧记录是李四的
        when(todoMapper.selectById(999L)).thenReturn(t);
        when(session.getAttribute("loginUser")).thenReturn("zhangsan");

        Todo body = new Todo(999L, "想改成我的标题", false);
        assertFalse(controller.updateTodo(body, session).isOk());    // 无权修改
        verify(todoMapper, never()).updateById(any(Todo.class));     // 没写库
    }

}
