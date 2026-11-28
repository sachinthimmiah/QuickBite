package com.quickbite.notification.service;

import org.apache.logging.log4j.message.SimpleMessage;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

	private final MailSender mailSender;

	public EmailService(MailSender mailSender) {
		super();
		this.mailSender = mailSender;
	}
	
	public void sendEmail(String to,String subject,String body) {
		
		SimpleMailMessage mailMessage=new SimpleMailMessage();
		
		mailMessage.setTo(to);
		mailMessage.setSubject(subject);
		mailMessage.setText(body);
		
		mailSender.send(mailMessage);
		
		System.out.println("email send successfully to " + to);
	}
}
