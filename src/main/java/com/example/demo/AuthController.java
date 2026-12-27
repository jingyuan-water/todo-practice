package com.example.demo;

import org.springframework.web.bind.annotation.GetMapping; //启动装置
import org.springframework.web.bind.annotation.RestController;

import org.springframework.beans.factory.annotation.Autowired;   //把sql映射建立一下，依赖注入
import java.util.List;

import org.springframework.web.bind.annotation.PostMapping; //增
import org.springframework.web.bind.annotation.RequestBody;

import org.springframework.security.crypto.bcrypt.BCrypt;   //加密

import jakarta.servlet.http.HttpSession;    //制作session，读写登陆状态

import io.jsonwebtoken.Claims;

@RestController
public class AuthController {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private JwtUtil jwtUtil;

    @GetMapping("/hello")
    public String Hello(){
        return "你好，这是我的第一个接口";
    }

    @PostMapping("/register")
    public Result register(@RequestBody RegisterRequest req) {
        if (req == null || req.getUsername() == null || req.getUsername().isBlank()
                || req.getPassword() == null || req.getPassword().isBlank()) {
            return Result.fail("请规范输入：用户名和密码不能为空");
        }
        String hash = BCrypt.hashpw(req.getPassword(), BCrypt.gensalt());
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPasswordHash(hash);
        try {
            return userMapper.insert(user) > 0 ? Result.ok("注册成功") : Result.fail("注册失败");
        } catch (Exception e) {
            System.out.println("注册失败: " + e.getMessage());
            return Result.fail("注册失败，用户名可能已存在");
        }
    }


    @PostMapping("/login")
    public Result login(@RequestBody RegisterRequest req, HttpSession session) {
        List<User> users = userMapper.selectList(null);
        User targetUser = users.stream()
                .filter(user -> user.getUsername().equals(req.getUsername()))
                .findFirst()
                .orElse(null);
        if (targetUser != null && BCrypt.checkpw(req.getPassword(), targetUser.getPasswordHash())) {
            session.setAttribute("loginUser", req.getUsername());
            long version = targetUser.getTokenVersion();
            String accessToken = jwtUtil.generateAccess(req.getUsername(), version);
            String refreshToken = jwtUtil.generateRefresh(req.getUsername(), version);
            TokenResponse tokens = new TokenResponse(
                    accessToken,
                    refreshToken,
                    jwtUtil.accessExpiresInSeconds(),
                    jwtUtil.refreshExpiresInSeconds()
            );
            return Result.ok("登录成功").data(tokens);
        }
        return Result.fail("用户名或密码错误");
    }

    @PostMapping("/auth/refresh")
    public Result refresh(@RequestBody RefreshRequest req) {
        if( req == null || req.getRefreshToken() == null || req.getRefreshToken().isBlank() ) {
            return Result.fail("请提供refreshToken");
        }
        try{ Claims claims = jwtUtil.parse(req.getRefreshToken());
            if(!"refresh".equals(claims.get("type",String.class))){
                return Result.fail("刷新令牌类型错误");
            }
            String username = claims.getSubject();
            List<User> users = userMapper.selectList(null);
            User targetUser = users.stream()
                    .filter(user -> user.getUsername().equals(username))
                    .findFirst()
                    .orElse(null);
            if (targetUser == null) { return Result.fail("用户不存在"); }
            long tokenVersion = claims.get("version", Number.class).longValue();
            if(tokenVersion != targetUser.getTokenVersion()){
                return Result.fail("刷新令牌已失效");
            }
            long newVersion = targetUser.getTokenVersion() + 1;
            targetUser.setTokenVersion(newVersion);
            if(userMapper.updateById(targetUser) > 0) {
                String accessToken = jwtUtil.generateAccess(username, newVersion);
                String refreshToken = jwtUtil.generateRefresh(username, newVersion);
                TokenResponse tokens = new TokenResponse(
                        accessToken,
                        refreshToken,
                        jwtUtil.accessExpiresInSeconds(),
                        jwtUtil.refreshExpiresInSeconds()
                );
                return Result.ok("刷新成功").data(tokens);
            }
            return Result.fail("刷新失败");
        }catch(Exception e){
            return Result.fail("刷新令牌无效或已过期");
        }
    }

    @GetMapping("/whoami")
    public String whoami(HttpSession session) {
        Object user = session.getAttribute("loginUser");   // 读取session上相应的登录信息
        if (user == null) {                                 // 没人登录
            return "未登录";
        }
        return "当前登录：" + user;                          // 当前用户
    }
    @GetMapping("/logout")
    public Result logout(HttpSession session) {
        session.invalidate();
        return Result.ok("已退出登录");
    }
}
