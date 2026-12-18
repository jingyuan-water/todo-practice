package com.example.demo;

import org.springframework.web.bind.annotation.GetMapping; //启动装置
import org.springframework.web.bind.annotation.RestController;

import org.springframework.beans.factory.annotation.Autowired;   //把sql映射建立一下
import java.util.List;

import org.springframework.web.bind.annotation.PostMapping; //增
import org.springframework.web.bind.annotation.RequestBody;


import org.springframework.web.bind.annotation.DeleteMapping;  //删
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.PutMapping;  //改

import org.springframework.security.crypto.bcrypt.BCrypt;   //加密

import jakarta.servlet.http.HttpSession;    //制作session

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; //防止越权

@RestController

public  class HelloController{
    @Autowired
    private TodoMapper todoMapper;
    @Autowired
    private UserMapper userMapper;

    @GetMapping("/hello")
    public String Hello(){
        return "你好，这是我的第一个接口";
    }
    @GetMapping("/todo")    //建立对应的映射与关系
    public List<Todo> todo(HttpSession session){
            if (session.getAttribute("loginUser") == null) {     // 没登录，直接拦回
            return null;
        }
        String me = (String) session.getAttribute("loginUser");   // 当前登录人
        QueryWrapper<Todo> qw = new QueryWrapper<>();              // 造一个空的条件清单
        qw.eq("owner", me);                                        // 加条件：owner 等于我
        return todoMapper.selectList(qw);                          // 带条件查（null的话全部都会被看到）

    }
    @PostMapping("/todo")
    public Result addTodo(@RequestBody Todo todo, HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return Result.fail("请先登录");
        }
        if (todo == null || todo.getId() == null || todo.getName() == null || todo.getName().isBlank()) {
            return Result.fail("请规范输入：标题不能为空，id 必填");
        }
        todo.setOwner((String) session.getAttribute("loginUser"));
        if (todoMapper.insert(todo) > 0) {
            return Result.ok("新增成功");
        }
        return Result.fail("新增失败");
    }

    @DeleteMapping("/todo/{id}")
    public Result deleteTodo(@PathVariable Long id, HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return Result.fail("请先登录");
        }
        String me = (String) session.getAttribute("loginUser");
        Todo old = todoMapper.selectById(id);
        if (old == null || !me.equals(old.getOwner())) {
            return Result.fail("待办不存在或无权删除");
        }
        if (todoMapper.deleteById(id) > 0) {
            return Result.ok("删除成功");
        }
        return Result.fail("删除失败");
    }

    @PutMapping("/todo")
    public Result updateTodo(@RequestBody Todo todo, HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return Result.fail("请先登录");
        }
        if (todo == null || todo.getId() == null || todo.getName() == null || todo.getName().isBlank()) {
            return Result.fail("请规范输入：标题不能为空，id 必填");
        }
        String me = (String) session.getAttribute("loginUser");
        Todo old = todoMapper.selectById(todo.getId());
        if (old == null || !me.equals(old.getOwner())) {
            return Result.fail("待办不存在或无权修改");
        }
        todo.setOwner(me);
        if (todoMapper.updateById(todo) > 0) {
            return Result.ok("修改成功");
        }
        return Result.fail("修改失败");
    }

    @GetMapping("/todo/{id}")   //查询特定的行（数据）
    public Todo getTodo(@PathVariable Long id,HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return null;
        }
        String me = (String) session.getAttribute("loginUser");
        Todo old = todoMapper.selectById(id);
        if (old == null || !me.equals(old.getOwner())) {
            return null;
        }
        return old;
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
            return Result.ok("登录成功");
        }
        return Result.fail("用户名或密码错误");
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