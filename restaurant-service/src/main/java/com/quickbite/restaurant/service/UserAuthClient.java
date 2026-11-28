package com.quickbite.restaurant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.quickbite.restaurant.dto.InternalUserAuthResponse;

@Service
public class UserAuthClient {

	
	  private final RestClient restClient;
	  
	  private final String internalApiKey;

	public UserAuthClient(@Value("${quickbite.user-service.base-url}")String baseUrl,@Value("${quickbite.user-service.internal-api-key}") String internalApiKey) {
		 
		this.restClient = RestClient.builder().baseUrl(baseUrl).build();
		this.internalApiKey = internalApiKey;
	}
	
	public InternalUserAuthResponse getUserAuth(String email) {
		
		 return restClient.get()
	                .uri(uriBuilder -> uriBuilder
	                        .path("/api/internal/users/auth")
	                        .queryParam("email", email)
	                        .build())
	                .header("X-Internal-Api-Key", internalApiKey)
	                .retrieve()
	                .body(InternalUserAuthResponse.class);
	}
	  
	  
}
