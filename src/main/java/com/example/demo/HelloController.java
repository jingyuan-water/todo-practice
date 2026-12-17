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
    @PostMapping("/todo")   //增
    public boolean addTodo(@RequestBody Todo todo,HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return false;    // 没登录，直接拦回
        }
        todo.setOwner((String) session.getAttribute("loginUser")); //防止越权
        return todoMapper.insert(todo) > 0;
    }
    @DeleteMapping("/todo/{id}")    //删
    public boolean deleteTodo(@PathVariable Long id,HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return false;
        }
        String me = (String) session.getAttribute("loginUser");
        Todo old = todoMapper.selectById(id);                     // 按 id 查出这条
        if (old == null || !me.equals(old.getOwner())) {
            return false;
        }
        return todoMapper.deleteById(id) > 0;
    }
    @PutMapping("/todo")    //改
    public boolean updateTodo(@RequestBody Todo todo,HttpSession session) {
        if (session.getAttribute("loginUser") == null) {
            return false;
        }
        String me = (String) session.getAttribute("loginUser");  // 我是谁
        Todo old = todoMapper.selectById(todo.getId());           // 查出库里这条
        if (old == null || !me.equals(old.getOwner())) {          // 不存在或不是我的 → 拒绝
            return false;
        }
        todo.setOwner(me);    // 再盖一次章，防前端伪造 owner
        return todoMapper.updateById(todo) > 0;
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
    public boolean register(@RequestBody RegisterRequest req) {
        String raw = req.getPassword();
        String hash = BCrypt.hashpw(raw, BCrypt.gensalt());

        User user = new User();
        user.setUsername(req.getUsername());
        user.setPasswordHash(hash);

        try{
        return userMapper.insert(user) > 0;
        }catch(Exception e){
            System.out.println("注册失败: " + e.getMessage());
            return false;
        }
    }

    @PostMapping("/login")
    public boolean login(@RequestBody RegisterRequest req,HttpSession session) {
        List<User> users = userMapper.selectList(null);
        User targetUser = users.stream()
                .filter(user->user.getUsername().equals(req.getUsername()))
                .findFirst()
                .orElse(null);
        if(targetUser != null){
            boolean ok = BCrypt.checkpw(req.getPassword(), targetUser.getPasswordHash());
            if(ok) {
                session.setAttribute("loginUser", req.getUsername());
            }
                return ok;
            }else{
                return false;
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
    public boolean logout(HttpSession session) {
        session.invalidate();
        return true;
    }

    @PostMapping("/changePassword")
    public boolean changePassword(@RequestBody ChangePasswordRequest req,HttpSession session){
        if(session.getAttribute("loginUser")==null){
        return false;
    }
    String me = (String) session.getAttribute("loginUser");
        QueryWrapper<User> qw = new QueryWrapper<>();
        qw.eq("username", me);
        User user = userMapper.selectOne(qw);

        if (user == null) { //没找到
            return false;
        }
        if (!BCrypt.checkpw(req.getOldPassword(), user.getPasswordHash())) {        // 校验旧密码
            return false;
        }
        String newHash = BCrypt.hashpw(req.getNewPassword(), BCrypt.gensalt());      // 新密码哈希后写回
        user.setPasswordHash(newHash);
        return userMapper.updateById(user) > 0;
    }
    @GetMapping("/me")
    public User me(HttpSession session) {
        User user = currentUser(session);
        if (user != null) user.setPasswordHash(null);   //把密码抹掉
        return user;   // 查不到时 currentUser 返回 null，这里也直接返回 null，正好
    }

    @PutMapping("/me")
    public boolean updateMe(@RequestBody User body, HttpSession session) {
        User user = currentUser(session);
        if (user == null) return false;   // 网关/查不到都变成 null，这里转 false
        user.setNickname(body.getNickname());
        user.setEmail(body.getEmail());
        return userMapper.updateById(user) > 0;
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