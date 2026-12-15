package com.example.demo;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;

@TableName("demo_todo")
public class Todo {
    private Long id;
    @TableField("title")
    private String name;
    private boolean done;
    private String owner;

    public Long getId(){ return id;}
    public String getName(){ return name;}
    public boolean isDone(){ return done;}
    public String getOwner(){return owner;}

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDone(boolean done) { this.done = done; }
    public void setOwner(String owner) { this.owner = owner; }

    public Todo(long id,String name,boolean done){
        this.id = id;
        this.name = name;
        this.done = done;
    }
}
