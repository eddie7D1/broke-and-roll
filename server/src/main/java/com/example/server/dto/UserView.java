package com.example.server.dto;

import java.util.Set;

public record UserView(Long id, String username, String email, Set<String> roles) {}
