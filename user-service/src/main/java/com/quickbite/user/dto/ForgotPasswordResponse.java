package com.quickbite.user.dto;

public class ForgotPasswordResponse {

	 private String message;
	    private String resetToken;
		public ForgotPasswordResponse(String message, String resetToken) {
			super();
			this.message = message;
			this.resetToken = resetToken;
		}
		public String getMessage() {
			return message;
		}
		public void setMessage(String message) {
			this.message = message;
		}
		public String getResetToken() {
			return resetToken;
		}
		public void setResetToken(String resetToken) {
			this.resetToken = resetToken;
		}
	    
	    
}
