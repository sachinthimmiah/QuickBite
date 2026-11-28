package com.quickbite.user.security;

import java.time.Instant;

public class PasswordResetToken {

	private String email;
	private String resetToken;
	private Instant expirytime;
	public PasswordResetToken(String email, String resetToken, Instant expirytime) {
		super();
		this.email = email;
		this.resetToken = resetToken;
		this.expirytime = expirytime;
	}
	
	public PasswordResetToken() {
	    super();
	}
	public String getEmail() {
		return email;
	}
	public void setEmail(String email) {
		this.email = email;
	}
	public String getResetToken() {
		return resetToken;
	}
	public void setResetToken(String resetToken) {
		this.resetToken = resetToken;
	}
	public Instant getExpirytime() {
		return expirytime;
	}
	public void setExpirytime(Instant expirytime) {
		this.expirytime = expirytime;
	}
	
	
}

