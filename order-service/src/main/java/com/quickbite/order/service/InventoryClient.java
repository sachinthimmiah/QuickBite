package com.quickbite.order.service;

import org.springframework.beans.factory.annotation.Qualifier;
 
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import com.quickbite.order.dto.InventoryReservationResponse;
import com.quickbite.order.dto.ReserveStockRequest;

@Service
public class InventoryClient {

	private final RestClient  inventoryRestClient;

	public InventoryClient(@Qualifier("inventoryRestClient") RestClient inventoryRestClient) {
		super();
		this.inventoryRestClient=inventoryRestClient;
	}
	
	public InventoryReservationResponse reserveStock(ReserveStockRequest request) {
		
		return  inventoryRestClient.post().uri("/api/inventory/reservations").body(request).retrieve().body(InventoryReservationResponse.class);
	}
	
	public InventoryReservationResponse confirmReservation(Long reservationId) {
		
		return inventoryRestClient.post().uri("/api/inventory/reservations/{reservationId}/confirm",reservationId).retrieve().body(InventoryReservationResponse.class);
	}
	
    public InventoryReservationResponse cancelConfirmReservation(Long reservationId) {
		
		return inventoryRestClient.post().uri("/api/inventory/reservations/{reservationId}/cancel-confirmed",reservationId).retrieve().body(InventoryReservationResponse.class);
	}
	
	public InventoryReservationResponse releaseReservation(Long reservationId) {
		
		return inventoryRestClient.post().uri("/api/inventory/reservations/{reservationId}/release",reservationId).retrieve().body(InventoryReservationResponse.class);
		
	}
	
	public InventoryReservationResponse getReservationById(Long reservationId) {
		
		return inventoryRestClient.get().uri("/api/inventory/reservations/{reservationId}",reservationId).retrieve().body(InventoryReservationResponse.class);
		
	}
	
	public InventoryReservationResponse getReservationByOrderAndItem( Long orderId,Long restaurantId,Long menuItemId) {
		
		try {
			
			 return inventoryRestClient.get()
			            .uri(paths -> paths
			                    .path("/api/inventory/reservations/lookup")
			                    .queryParam("orderId", orderId)
			                    .queryParam("restaurantId", restaurantId)
			                    .queryParam("menuItemId", menuItemId)
			                    .build())
			            .retrieve()
			            .body(InventoryReservationResponse.class);
		}catch (HttpClientErrorException.NotFound e) {
			return null;
		}
	
	}
}
