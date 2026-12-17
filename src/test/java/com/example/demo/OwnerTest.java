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
}
