package com.quickbite.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
 
@Service
public class EmailService {

	@Value("${quickbite.frontend.url}")
	private String frontendUrl;
	
	private final JavaMailSender mailSender;

	public EmailService(JavaMailSender mailSender) {
		super();
		this.mailSender = mailSender;
	}
	
	public void sendPasswordresetemail(String toEmail,String resetToken) {
		
		String resetLink = frontendUrl + "/reset-password?token=" + resetToken;

	    SimpleMailMessage mailMessage = new SimpleMailMessage();

	    mailMessage.setTo(toEmail);
	    mailMessage.setSubject("QuickBite - Password Reset");

	    mailMessage.setText(
	        "We received a request to reset your QuickBite password.\n\n"
	        + "Click the link below to reset your password:\n\n"
	        + resetLink + "\n\n"
	        + "This link expires in 15 minutes.\n"
	        + "If you did not request this, please ignore this email."
	    );

	    mailSender.send(mailMessage);
	}
}
