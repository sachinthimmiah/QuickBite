package com.quickbite.payment.service;

 
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.quickbite.payment.dto.OrderResponse;
import com.quickbite.payment.exception.OrderNotFoundException;

@Service
public class OrderClient {

	private final RestClient client;

	@Value("${quickbite.internal.api-key}")
	private String internalApiKey;
	
	public OrderClient(RestClient.Builder client) {
		super();
		this.client  = client.baseUrl("http://localhost:8083").build();
	}
	
	public OrderResponse getOrderById(Long orderId) {
		
		try {
			
			return client.get().uri("/api/orders/{orderId}",orderId).retrieve().body(OrderResponse.class);
		}catch (HttpClientErrorException ex) {
			throw new OrderNotFoundException("order not found");
		}
	}
	
	public OrderResponse confirmOrderAfterPayment(Long orderId) {
		
		return client.put().uri("/api/orders/{orderId}/confirm-payment",orderId).header("X-Internal-Api-Key",internalApiKey).retrieve().body(OrderResponse.class);
	}
	
	
}
