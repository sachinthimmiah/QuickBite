package com.quickbite.notification.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.quickbite.notification.dto.UserResponse;

@Component
public class UserClient {
	
	private RestClient restClient;

	@Value("${internal.api.key}")
	private String internalApiKey;

	public UserClient(RestClient restClient) {
		super();
		this.restClient = restClient;
	}
	
	
	public UserResponse getUserById(Long userId) {
		
		return restClient.get().uri("/api/internal/users/{id}",userId).header("X-Internal-Api-Key", internalApiKey).retrieve().body(UserResponse.class);
	}
}
