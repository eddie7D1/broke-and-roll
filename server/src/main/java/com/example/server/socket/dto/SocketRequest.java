package com.example.server.socket.dto;

public class SocketRequest {
    public String type;

    // login
    public String username;
    public String password;

    // start session
    public Long scenarioId;

    // choose / txns / report
    public Long sessionId;
    public String actionCode;

    public SocketRequest() {}
}
