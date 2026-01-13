package com.example.server.socket.dto;

public class SocketResponse {
    public boolean ok;
    public String type;
    public Object data;
    public String error;

    public SocketResponse() {}

    public static SocketResponse ok(String type, Object data) {
        SocketResponse r = new SocketResponse();
        r.ok = true;
        r.type = type;
        r.data = data;
        return r;
    }

    public static SocketResponse fail(String type, String error) {
        SocketResponse r = new SocketResponse();
        r.ok = false;
        r.type = type;
        r.error = error;
        return r;
    }
}
