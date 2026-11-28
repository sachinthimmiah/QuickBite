package com.quickbite.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ResetPasswordRequest {

	@NotBlank(message = "token is required")
	private String resetToken;
	
	@NotBlank(message = "new password is required")
	@Size(min=8,max=72,message = "password must between 8 to 72 characters")
	@Pattern(
		    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&]).+$",
		    message = "Password must contain uppercase, lowercase, number, and special character"
		)
	private String newPassword;

	public ResetPasswordRequest() {
		 
	}

	public String getResetToken() {
		return resetToken;
	}

	public void setResetToken(String resetToken) {
		this.resetToken = resetToken;
	}

	public String getNewPassword() {
		return newPassword;
	}

	public void setNewPassword(String newPassword) {
		this.newPassword = newPassword;
	}
	
	
}
