package com.quickbite.notification.service;

import org.springframework.stereotype.Service;

import com.quickbite.notification.client.UserClient;
import com.quickbite.notification.dto.OrderEvent;
import com.quickbite.notification.dto.UserResponse;

@Service
public class NotificationService {
	
	private final UserClient userClient;
	
	private final EmailService emailService;
	

	public NotificationService(UserClient userClient,EmailService emailService) {
		super();
		this.userClient = userClient;
		this.emailService=emailService;
	}



	public void sendOrderNotification(OrderEvent event) {
		
		UserResponse response=userClient.getUserById(event.getUserId());
		
		System.out.println("new order event received");
		System.out.println("Event Type: " + event.getEventType());
	    System.out.println("Order ID: " + event.getOrderId());
	    System.out.println("User Name: " + response.getName());
	    System.out.println("User Email: " + response.getEmail());
	    System.out.println("Restaurant ID: " + event.getRestaurantId());
	    System.out.println("Total Amount: " + event.getTotalAmount());
	    System.out.println("Order Status: " + event.getOrderStatus());
	    
	    
	    String subject = "QuickBite Order Update - #" + event.getOrderId();

        String body = "Hi " + response.getName() + ",\n\n"
                + "Your order has been updated.\n\n"
                + "Order ID: " + event.getOrderId() + "\n"
                + "Restaurant ID: " + event.getRestaurantId() + "\n"
                + "Total Amount: Rs. " + event.getTotalAmount() + "\n"
                + "Order Status: " + event.getOrderStatus() + "\n\n"
                + "Thank you for ordering with QuickBite!";
        
        
        emailService.sendEmail(response.getEmail(), subject, body);
        
       
        
      
		
	}
}
