package com.quickbite.restaurant.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.quickbite.restaurant.dto.InternalUserAuthResponse;
import com.quickbite.restaurant.entity.Restaurant;
import com.quickbite.restaurant.exception.RestaurantNotFoundException;
import com.quickbite.restaurant.repository.RestaurantRepository;
import com.quickbite.restaurant.service.UserAuthClient;

@Service
public class RestaurantAuthorizationService {

	private final UserAuthClient authClient;
	private final RestaurantRepository restaurantRepository;
	public RestaurantAuthorizationService(UserAuthClient authClient, RestaurantRepository restaurantRepository) {
		super();
		this.authClient = authClient;
		this.restaurantRepository = restaurantRepository;
	}
	
	public InternalUserAuthResponse getAuthenticatedUser(String email) {
		
		if(email==null || email.isBlank()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"missing identifty");
		}
		
		InternalUserAuthResponse authResponse;
		
		try {
			
			authResponse=authClient.getUserAuth(email);
		}catch (Exception e) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE," unable to verify the user");
		}
		
		if(authResponse ==null || authResponse.id()==null  || authResponse.role() ==null || !email.equalsIgnoreCase(authResponse.email()))
		{
			
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,"invalid user identity");
		}
		
		return authResponse;
	}
	
	public Long requireRestaurantCreator(String email) {
		
		InternalUserAuthResponse authResponse=getAuthenticatedUser(email);
		
		if(!isAdmin(authResponse) && !isOwner(authResponse)) {
			
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,"only resturants owner and admin can create restaursnt");
		}
		
		return authResponse.id();
	}
	
	private boolean isAdmin(InternalUserAuthResponse response) {
		return "ADMIN".equalsIgnoreCase(response.role());
	}
	
	private boolean isOwner(InternalUserAuthResponse response) {
		return "RESTAURANT_OWNER".equalsIgnoreCase(response.role());
	}
	
	public void requireRestaurantAccess(String email,Long restaurantId) {
		
		InternalUserAuthResponse authResponse=getAuthenticatedUser(email);
		
		
		if(isAdmin(authResponse)) {
			return;
		}
		
		if(!isOwner(authResponse)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Restaurant access denied");
			
		}
		
		Restaurant restaurant=restaurantRepository.findById(restaurantId).orElseThrow(()-> new RestaurantNotFoundException("restaurant not found"));
		
		if(restaurant.getOwnerId() ==null || !restaurant.getOwnerId().equals(authResponse.id())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You do not own this restaurant");
			
		}
	}
	
	
	
	
}
