package com.quickbite.order.service;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.quickbite.order.dto.MenuItemResponse;

@Service
public class RestaurantClient {
	
	private final RestClient client;

	public RestaurantClient(@Qualifier("restaurantRestClient") RestClient client) {
		super();
		this.client = client;
	}
	

	//get all availablr items for resturnatid from resturant service
	public List<MenuItemResponse> getAvailableMenuItems(Long restaurantId){
		
		try {
			
			MenuItemResponse[] items=client.get()
					.uri("/api/menu-items/restaurant/{restaurant_id}/available",restaurantId).retrieve().body(MenuItemResponse[].class);
			
			if(items==null) {
				throw new IllegalStateException("empty response by restaurant : " + restaurantId);
			}
			
			return Arrays.asList(items);
		}catch (RestClientException ex) {
			throw new RestClientException("Unable to communicate with Restaurant Service" + ex);
		}
	}

}
