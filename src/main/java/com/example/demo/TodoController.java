package com.example.demo;

import org.springframework.web.bind.annotation.GetMapping; //启动装置
import org.springframework.web.bind.annotation.RestController;

import org.springframework.beans.factory.annotation.Autowired;   //把sql映射建立一下，依赖注入
import java.util.List;

import org.springframework.web.bind.annotation.PostMapping; //增
import org.springframework.web.bind.annotation.RequestBody;


import org.springframework.web.bind.annotation.DeleteMapping;  //删
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.PutMapping;  //改

import jakarta.servlet.http.HttpSession;    //制作session，读写登陆状态

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; //防止越权，识别owner

@RestController
public class TodoController {
    @Autowired
    private TodoMapper todoMapper;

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
}
