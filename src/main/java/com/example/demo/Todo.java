package com.example.demo;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.time.LocalDateTime;


@TableName("demo_todo")
public class Todo {
    private Long id;
    @TableField("title")
    private String name;
    private boolean done;
    private String owner;
    private String content;
    @TableField("created_at")
    private LocalDateTime createdAt;

    public Long getId(){ return id;}
    public String getName(){ return name;}
    public boolean isDone(){ return done;}
    public String getOwner(){return owner;}
    public String getContent(){return content;}
    public LocalDateTime getCreatedAt(){return createdAt;}

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDone(boolean done) { this.done = done; }
    public void setOwner(String owner) { this.owner = owner; }
    public void setContent(String content) { this.content = content; }
    public void setCreatedAt(LocalDateTime creatAt) { this.createdAt = creatAt; }

    public Todo(long id,String name,boolean done){
        this.id = id;
        this.name = name;
        this.done = done;
    }
}
