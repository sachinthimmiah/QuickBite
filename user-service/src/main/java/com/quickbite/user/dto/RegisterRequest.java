package com.quickbite.user.dto;

import jakarta.validation.constraints.Email;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

	@NotBlank(message = "name cannot be empty")
	@Size(max = 100,message = "name cannot exceed 100 characters")
	private String name;
	
	@NotBlank(message = "email is required")
	@Email(message = "enter valid email")
	@Size(max = 150,message = "email cannot exceed 150 characters")
	private String email;
	
	@NotBlank(message = "password is required")
	@Size(min=8,max=72,message = "password must between 8 to 72 characters")
	@Pattern(
		    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&]).+$",
		    message = "Password must contain uppercase, lowercase, number, and special character"
		)
	private String password;

	public RegisterRequest()
	{
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}
	
	
}
