package com.example.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RefreshTest {
    @Mock UserMapper userMapper;
    @Mock JwtUtil jwtUtil;
    @InjectMocks AuthController controller;

    @Test
    void refreshSuccessRotatesVersion(){    //成功刷新测试
        Claims claims = Jwts.claims()
                .subject("zhangsan")
                .add("type", "refresh")
                .add("version", 0L)
                .build();
        User u = new User();
        u.setUsername("zhangsan");
        u.setTokenVersion(0L);
        when(jwtUtil.parse("oldRefresh")).thenReturn(claims);
        when(userMapper.selectList(null)).thenReturn(List.of(u));
        when(userMapper.updateById(any(User.class))).thenReturn(1);
        when(jwtUtil.generateAccess("zhangsan", 1L)).thenReturn("newAccess");
        when(jwtUtil.generateRefresh("zhangsan", 1L)).thenReturn("newRefresh");
        when(jwtUtil.accessExpiresInSeconds()).thenReturn(900L);
        when(jwtUtil.refreshExpiresInSeconds()).thenReturn(604800L);
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken("oldRefresh");
        Result result = controller.refresh(req);
        assertTrue(result.isOk());
        assertEquals(1L, u.getTokenVersion());
        TokenResponse tokens = (TokenResponse) result.getData();
        assertEquals("newRefresh", tokens.getRefreshToken());
        assertEquals("newAccess", tokens.getAccessToken());
        assertEquals(900L,tokens.getAccessExpiresIn());
        assertEquals(604800L,tokens.getRefreshExpiresIn());
    }

    @Test
    void oldRefreshTokenReusedRejected(){   //旧的票被重新使用被拒绝
        Claims claims = Jwts.claims()
                .subject("zhangsan")
                .add("type", "refresh")
                .add("version", 0L)
                .build();
        User u = new User();
        u.setUsername("zhangsan");
        u.setTokenVersion(1L);
        when(jwtUtil.parse("oldRefresh")).thenReturn(claims);
        when(userMapper.selectList(null)).thenReturn(List.of(u));
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken("oldRefresh");
        Result result = controller.refresh(req);
        assertFalse(result.isOk());
        assertEquals("刷新令牌已失效", result.getMsg());
        verify(userMapper, never()).updateById(any(User.class));
        verify(jwtUtil, never()).generateAccess(anyString(), anyLong());
    }

    @Test
    void accessTokenCannotRefresh(){    //用Access冒充Refresh
        Claims claims = Jwts.claims()
                .subject("zhangsan")
                .add("type", "access")
                .add("version", 0L)
                .build();
        when(jwtUtil.parse("accessToken")).thenReturn(claims);
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken("accessToken");
        Result result = controller.refresh(req);
        assertFalse(result.isOk());
        assertEquals("刷新令牌类型错误", result.getMsg());
        verify(userMapper, never()).selectList(null);
    }

    @Test
    void expiredOrTamperedRefreshRejected(){        //过期或无效令牌被禁止
        when(jwtUtil.parse("badToken")).thenThrow(new RuntimeException("expired"));
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken("badToken");
        Result result = controller.refresh(req);
        assertFalse(result.isOk());
        assertEquals("刷新令牌无效或已过期", result.getMsg());
        verify(userMapper, never()).selectList(null);
    }

    @Test
    void blankRefreshTokenRejected(){   //空白输入不让入库
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken("   ");
        Result result = controller.refresh(req);
        assertFalse(result.isOk());
        assertEquals("请提供refreshToken", result.getMsg());
        verify(jwtUtil,never()).parse(anyString());
    }

    @Test
    void updateFailureDoesNotIssueTokens(){     //失败了，不准碰库
        Claims claims = Jwts.claims()
                .subject("zhangsan")
                .add("type", "refresh")
                .add("version", 0L)
                .build();
        User u = new User();
        u.setUsername("zhangsan");
        u.setTokenVersion(0L);
        when(jwtUtil.parse("validRefresh")).thenReturn(claims);
        when(userMapper.selectList(null)).thenReturn(List.of(u));
        when(userMapper.updateById(any(User.class))).thenReturn(0);
        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken("validRefresh");
        Result result = controller.refresh(req);
        assertFalse(result.isOk());
        assertEquals("刷新失败", result.getMsg());
        verify(jwtUtil, never()).generateAccess(anyString(), anyLong());
    }
}
