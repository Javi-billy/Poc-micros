package com.example.gateway.security;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final JwtService jwtService;

	public AuthController(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	public record LoginRequest(String username, String password) {
	}

	public record LoginResponse(String token, String username, String role) {
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody LoginRequest request) {
		if ("admin".equals(request.username()) && "1234".equals(request.password())) {
			String token = jwtService.generateToken("admin", "ROLE_ADMIN");
			return ResponseEntity.ok(new LoginResponse(token, "admin", "ROLE_ADMIN"));
		}
		if ("user".equals(request.username()) && "1234".equals(request.password())) {
			String token = jwtService.generateToken("user", "ROLE_USER");
			return ResponseEntity.ok(new LoginResponse(token, "user", "ROLE_USER"));
		}
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Credenciales incorrectas"));
	}
}