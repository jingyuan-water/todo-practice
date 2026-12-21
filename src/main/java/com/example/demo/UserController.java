package com.example.demo;

import org.springframework.web.bind.annotation.GetMapping; //启动装置
import org.springframework.web.bind.annotation.RestController;

import org.springframework.beans.factory.annotation.Autowired;   //把sql映射建立一下，依赖注入

import org.springframework.web.bind.annotation.PostMapping; //增
import org.springframework.web.bind.annotation.RequestBody;

import org.springframework.web.bind.annotation.PutMapping;  //改

import org.springframework.security.crypto.bcrypt.BCrypt;   //加密

import jakarta.servlet.http.HttpSession;    //制作session，读写登陆状态

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; //防止越权，识别owner

@RestController
public class UserController {

    @Autowired
    private UserMapper userMapper;

    @PostMapping("/changePassword")
    public Result changePassword(@RequestBody ChangePasswordRequest req, HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return Result.fail("请先登录");
        }
        String me = (String) session.getAttribute("loginUser");
        QueryWrapper<User> qw = new QueryWrapper<>();
        qw.eq("username", me);
        User user = userMapper.selectOne(qw);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        if (!BCrypt.checkpw(req.getOldPassword(), user.getPasswordHash())) {
            return Result.fail("旧密码不正确");
        }
        String newHash = BCrypt.hashpw(req.getNewPassword(), BCrypt.gensalt());
        user.setPasswordHash(newHash);
        return userMapper.updateById(user) > 0 ? Result.ok("密码修改成功") : Result.fail("修改失败");
    }

    @GetMapping("/me")
    public User me(HttpSession session) {
        User user = currentUser(session);
        if (user != null) user.setPasswordHash("******");   // 用掩码替代真实哈希，不泄露
        return user;   // 查不到时 currentUser 返回 null，这里也直接返回 null，正好
    }

    @PutMapping("/me")
    public Result updateMe(@RequestBody User body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) {
            return Result.fail("请先登录");
        }
        user.setNickname(body.getNickname());
        user.setEmail(body.getEmail());
        return userMapper.updateById(user) > 0 ? Result.ok("资料更新成功") : Result.fail("更新失败");
    }



    private User currentUser(HttpSession session) {
        if (session.getAttribute("loginUser") == null) return null;
        String me = (String) session.getAttribute("loginUser");
        QueryWrapper<User> qw = new QueryWrapper<>();
        qw.eq("username", me);
        User user = userMapper.selectOne(qw);
        if (user == null) {
            System.out.println("currentUser: 未找到用户 " + me);
        }
        return user;
    }
}
