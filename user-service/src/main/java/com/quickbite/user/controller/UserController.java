package com.quickbite.user.controller;

import java.util.Map;
import java.util.List;
import com.quickbite.user.dto.AdminUserResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.user.dto.ChangePasswordRequest;
import com.quickbite.user.dto.ForgotPasswordRequest;
import com.quickbite.user.dto.ForgotPasswordResponse;
import com.quickbite.user.dto.LoginRequest;
import com.quickbite.user.dto.LoginResponse;
import com.quickbite.user.dto.RegisterRequest;
import com.quickbite.user.dto.ResetPasswordRequest;
import com.quickbite.user.dto.UpdateUserRequest;
import com.quickbite.user.dto.UserResponse;
import com.quickbite.user.security.TokenBlacklistService;
import com.quickbite.user.service.ClientIpService;
import com.quickbite.user.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {
	
	
	private UserService userService;
	private final TokenBlacklistService tokenBlacklistService;
	private final ClientIpService ipService;
	

	public UserController(UserService userService ,TokenBlacklistService tokenBlacklistService,
			ClientIpService	ipService) {
	
		this.userService = userService;
		this.tokenBlacklistService=tokenBlacklistService;
		this.ipService=ipService;
	}
	
	@PostMapping("/register")
	public ResponseEntity<UserResponse> registerUser(@Valid @RequestBody RegisterRequest request){
		//pass to user service and data stored in response
		UserResponse response=userService.registerUser(request);
		
		//return there response.
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
}
	
	@PostMapping("/login")
	public ResponseEntity<LoginResponse> loginUser(@Valid @RequestBody LoginRequest request, jakarta.servlet.http.HttpServletRequest httpRequest){
		
		String clientip=ipService.getclientip(httpRequest);
		//pass to user service and data stored in response
		LoginResponse response=userService.LoginUser(request,clientip);
		
		//return there response.
		return ResponseEntity.ok(response);
}
	
	@GetMapping("/getuser")
	public UserResponse getUserdetails(Authentication authentication){
		
		
		return userService.getUser(authentication.getName());
	}
	
	@GetMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN') or @userService.isCurrentUser(#id, authentication.name)")
	public UserResponse getUserdetailsByid(@PathVariable Long id){
		
		return userService.getUserByid(id);
	}
	
	 
	
	@PutMapping("/update")
	public UserResponse updateUserDetails(@Valid @RequestBody UpdateUserRequest request,Authentication authentication){
		
		return userService.UpdateUser(authentication.getName(),request);
		//updating through jwt
	}
	
	@PutMapping("/pass")
	public ResponseEntity<Map<String,String>> updateUserDetails(@Valid @RequestBody ChangePasswordRequest request,Authentication authentication,HttpServletRequest servletRequest){
		
		userService.Changepassword(authentication.getName(),request);
		
		//after changing the password make sure jwt need to balcklist
		String authheader=servletRequest.getHeader("Authorization");
		
		String token=authheader.substring(7);
	tokenBlacklistService.blacklisttoken(token);
		//updating through jwt
		  return ResponseEntity.ok(
		            Map.of("message", "Password changed successfully")
		    );
		
	}
	
	@PostMapping("/forgot-pass")
	public ResponseEntity<ForgotPasswordResponse> forgotpassword(@Valid @RequestBody ForgotPasswordRequest request){
 
		ForgotPasswordResponse response=userService.forgotpassword(request.getEmail());
		
		//return there response.
		return ResponseEntity.ok(response);
}
	
	@PostMapping("/reset-pass")
	public ResponseEntity<Map<String,String>> resetpassword(@Valid @RequestBody ResetPasswordRequest request){
 
		 userService.resetpassword(request);
		
		//return there response.
		return ResponseEntity.ok(Map.of("message","password reset successfull"));
}
	
	@PostMapping("/logout")
	public ResponseEntity<Map<String,String>> logout(HttpServletRequest request){
		
		String authheader=request.getHeader("Authorization");
		
		if(authheader==null || !authheader.startsWith("Bearer ")) {
			return ResponseEntity.badRequest().body(Map.of("message","Bearer token is required"));
		}
		
		String token = authheader.substring(7);
		
		//balcklist the token after calling logout
		tokenBlacklistService.blacklisttoken(token);
		
		  return ResponseEntity.ok(
		            Map.of("message", "Logout successful"));
		
		
	}
	
	@GetMapping("/admin/test")
	@PreAuthorize("hasRole('ADMIN')")
	public String adminTest() {
	    return "Admin access granted";
	}
	
	@PatchMapping("/{userId}/role")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Map<String, String>> updateUserRole(
	        @PathVariable Long userId,
	        @RequestParam String role,
	        Authentication authentication) {

	    if (userService.isCurrentUser(
	            userId, authentication.getName())) {

	        return ResponseEntity.badRequest().body(
	                Map.of("message",
	                        "You cannot change your own role"));
	    }

	    userService.updateUserRole(userId, role);

	    return ResponseEntity.ok(
	            Map.of("message", "user role updated"));
	}
	
	@GetMapping("/admin/all")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<AdminUserResponse>> getAllUsers() {

	    return ResponseEntity.ok(
	            userService.getAllUsers());
	}

}
