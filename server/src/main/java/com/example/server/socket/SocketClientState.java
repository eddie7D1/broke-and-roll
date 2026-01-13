package com.example.server.socket;

public class SocketClientState {
    public Long userId;
    public String username;

    public boolean isLoggedIn() {
        return userId != null;
    }
}
