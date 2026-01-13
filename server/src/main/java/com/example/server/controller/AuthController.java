package com.example.server.controller;

import com.example.server.dto.RegisterRequest;
import com.example.server.entity.User;
import com.example.server.repository.UserRepo;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepo userRepo;
    private final PasswordEncoder encoder;

    public AuthController(UserRepo userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
        if (userRepo.existsByUsername(req.username())) {
            return ResponseEntity.badRequest().body("Username already taken");
        }
        if (userRepo.existsByEmail(req.email())) {
            return ResponseEntity.badRequest().body("Email already used");
        }

        User u = new User(req.username(), req.email(), encoder.encode(req.password()));
        userRepo.save(u);
        return ResponseEntity.ok("Registered");
    }
}
