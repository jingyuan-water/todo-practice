package com.example.demo;

public class Result {
    private boolean ok;
    private String msg;
    private Object data;

    public Result() {}

    public Result(boolean ok, String msg) {
        this.ok = ok;
        this.msg = msg;
    }

    public static Result ok(String msg) {
        return new Result(true, msg);
    }

    public static Result fail(String msg) {
        return new Result(false, msg);
    }

    public boolean isOk() {
        return ok;
    }

    public String getMsg() {
        return msg;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
    public Object getData() { return data; }
    public Result data(Object data) { this.data = data; return this; }
}
