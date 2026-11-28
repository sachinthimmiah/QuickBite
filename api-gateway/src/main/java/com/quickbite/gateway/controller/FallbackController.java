package com.quickbite.gateway.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
 
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

	@RequestMapping("/user")
	public ResponseEntity<Map<String,String>> userFallBack(){
		
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("message","user service is unavaialble, try later"));
	}
	
	
	@RequestMapping("/order")
	public ResponseEntity<Map<String,String>> orderFallBack(){
		
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("message","order service is unavaialble, try later"));
	}
	
	
	@RequestMapping("/restaurant")
	public ResponseEntity<Map<String,String>> restaurantFallBack(){
		
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("message","restaurant service is unavaialble, try later"));
	}
	
	
	@RequestMapping("/notification")
	public ResponseEntity<Map<String,String>> notificationFallBack(){
		
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("message","notification service is unavaialble, try later"));
	}
	
	
	@RequestMapping("/inventory")
	public ResponseEntity<Map<String,String>> inventoryFallBack(){
		
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("message","inventory service is unavaialble, try later"));
	}
	
	@RequestMapping("/payments")
	public ResponseEntity<Map<String,String>> paymentsFallBack(){
		
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(Map.of("message","payment service is unavaialble, try later"));
	}
}
