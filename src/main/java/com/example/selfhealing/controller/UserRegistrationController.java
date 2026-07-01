package com.example.selfhealing.controller;

import com.example.selfhealing.dto.LoginRequest;
import com.example.selfhealing.dto.RegistrationRequest;
import com.example.selfhealing.service.CsvStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User Registration", description = "Endpoints for user management")
public class UserRegistrationController {

    private final CsvStorageService csvStorageService;

    public UserRegistrationController(CsvStorageService csvStorageService) {
        this.csvStorageService = csvStorageService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user", description = "Collects user details and saves them to a CSV file.")
    public ResponseEntity<?> register(@Valid @RequestBody RegistrationRequest request) {
        try {
            csvStorageService.saveUser(request);
            return ResponseEntity.ok(Map.of("message", "User registered successfully", "user", request.getUsername()));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Could not save user data: " + e.getMessage()));
        }
    }

    @PostMapping("/login")
    @Operation(summary = "Login and get user info", description = "Retrieves user details if username and password match.")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            RegistrationRequest user = csvStorageService.findUser(request.getUsername(), request.getPassword());
            if (user != null) {
                return ResponseEntity.ok(user);
            } else {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
            }
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Could not read user data: " + e.getMessage()));
        }
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationExceptions(org.springframework.web.bind.MethodArgumentNotValidException ex) {
        java.util.List<Map<String, Object>> errors = new java.util.ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> {
            Map<String, Object> err = new java.util.HashMap<>();
            err.put("field", error.getField());
            err.put("defaultMessage", error.getDefaultMessage());
            err.put("rejectedValue", error.getRejectedValue());
            errors.add(err);
        });
        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }
}
