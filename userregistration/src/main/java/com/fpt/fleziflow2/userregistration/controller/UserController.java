package com.fpt.fleziflow2.userregistration.controller;

import java.time.Duration;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fpt.fleziflow2.userregistration.service.JwtService;
import com.fpt.fleziflow2.userregistration.dto.UserDTO;
import com.fpt.fleziflow2.userregistration.dto.UserCredentialsDTO;
import com.fpt.fleziflow2.userregistration.exception.UserExistsException;
import com.fpt.fleziflow2.userregistration.exception.UserValidationException;
import com.fpt.fleziflow2.userregistration.service.UserService;

@RestController
public class UserController {

	private final UserService userService;
	private final JwtService jwtService;

	public UserController(UserService userService, JwtService jwtService) {
		this.userService = userService;
		this.jwtService = jwtService;
	}

	@PostMapping("/register")
	public ResponseEntity<?> register(@RequestBody UserCredentialsDTO registrationDTO) {
		try {
			UserDTO user = userService.addUser(registrationDTO);
			return ResponseEntity.status(HttpStatus.CREATED).body(user);
		} catch (UserExistsException exception) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
		} catch (UserValidationException exception) {
			return ResponseEntity.badRequest().body(exception.getMessage());
		}
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody UserCredentialsDTO credentials, HttpServletRequest request) {
		try {
			return userService.authenticate(credentials)
					.<ResponseEntity<?>>map(email -> {
						var token = jwtService.createToken(email);
						ResponseCookie authCookie = ResponseCookie.from("AUTH_TOKEN", token.get("token"))
								.httpOnly(true)
								.secure(request.isSecure())
								.sameSite("Lax")
								.path("/")
								.maxAge(Duration.ofHours(1))
								.build();
						return ResponseEntity.ok()
								.header("Set-Cookie", authCookie.toString())
								.body(token);
					})
					.orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
							.body("Invalid email or password"));
		} catch (UserValidationException exception) {
			return ResponseEntity.badRequest().body(exception.getMessage());
		}
	}
}
