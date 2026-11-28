package com.quickbite.user.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.user.dto.InternalUserAuthResponse;
import com.quickbite.user.dto.UserResponse;
import com.quickbite.user.service.UserService;

@RestController
@RequestMapping("/api/internal/users")
public class InternalUserController {

	
	private final UserService userService;

	@Value("${internal.api.key}")
	private String internalApiKey;
	
	public InternalUserController(UserService userService) {
		super();
		this.userService = userService;
	}
	
	@GetMapping("/{id}")
	public ResponseEntity<UserResponse> getUserById(@PathVariable Long id,@RequestHeader("X-Internal-Api-Key") String apiKey){
		 
		boolean validkey=MessageDigest.isEqual(internalApiKey.getBytes(StandardCharsets.UTF_8),apiKey.getBytes(StandardCharsets.UTF_8));
		
		if(!validkey) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		
		return ResponseEntity.ok(userService.getUserByid(id));
		
	}
	
	@GetMapping("/auth")
	public ResponseEntity<InternalUserAuthResponse> getUserAuth(@RequestParam String email,@RequestHeader("X-Internal-Api-Key") String apiKey){
		 
		boolean validkey=MessageDigest.isEqual(internalApiKey.getBytes(StandardCharsets.UTF_8),apiKey.getBytes(StandardCharsets.UTF_8));
		
		if(!validkey) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		
		return ResponseEntity.ok(userService.getInternalUserAuth(email));
		
	}
	
	
}
