package com.quickbite.inventory.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.inventory.dto.AddStockRequest;
import com.quickbite.inventory.dto.CreateInventoryRequest;
import com.quickbite.inventory.dto.InventoryReservationResponse;
import com.quickbite.inventory.dto.InventoryResponse;
import com.quickbite.inventory.dto.ReserveStockRequest;
import com.quickbite.inventory.dto.UpdateInventoryRequest;
import com.quickbite.inventory.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

	private final InventoryService inventoryService;

	public InventoryController(InventoryService inventoryService) {
		super();
		this.inventoryService = inventoryService;
	}
	
	
	@PostMapping
	public ResponseEntity<InventoryResponse> createInventory(
	        @Valid @RequestBody CreateInventoryRequest request) {

	    InventoryResponse response =
	            inventoryService.createInventory(request);

	    return new ResponseEntity<>(
	            response, HttpStatus.CREATED);
	}
	
	@GetMapping("/{id}")
	public ResponseEntity<InventoryResponse> getInventoryById(@PathVariable Long id){
		
		return ResponseEntity.ok(inventoryService.getInventoryById(id));
	}
	
	
	@GetMapping("/restaurant/{restaurantId}")
	public ResponseEntity<List<InventoryResponse>> getInventoryByRestaurantId(@PathVariable Long restaurantId){
		
		 List<InventoryResponse> responses=inventoryService.getInventoryByRestaurantId(restaurantId);
		 
		 return ResponseEntity.ok(responses);
	}
	
	@PutMapping("/{id}")
	public ResponseEntity<InventoryResponse> updateInventory(@PathVariable Long id,@Valid @RequestBody UpdateInventoryRequest request){
		
		return ResponseEntity.ok(inventoryService.updateInventory(id, request));
	}
	
	@PutMapping("/{id}/add-stock")
	public ResponseEntity<InventoryResponse> addStcok(@PathVariable Long id,@Valid @RequestBody AddStockRequest request){
		
		return ResponseEntity.ok(inventoryService.addStock(id, request));
	}
	
	@PostMapping("/reservations")
	public ResponseEntity<InventoryReservationResponse> reserveStock(@Valid @RequestBody ReserveStockRequest request){
		
		return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.reserveStock(request));
	}
	
	@PostMapping("/reservations/{reservationId}/confirm")
	public ResponseEntity<InventoryReservationResponse> confirmReservation(@PathVariable Long reservationId){
		
		return ResponseEntity.ok(inventoryService.confirmReservation(reservationId));
	}
	
	
	@PostMapping("/reservations/{reservationId}/cancel-confirmed")
	public ResponseEntity<InventoryReservationResponse> cancelConfirmedReservation(@PathVariable Long reservationId){
		
		return ResponseEntity.ok(inventoryService.cancelConfirmedReservation(reservationId));
	}
	
	@PostMapping("/reservations/{reservationId}/release")
	public ResponseEntity<InventoryReservationResponse> releaseReservation(@PathVariable Long reservationId){
		
		return ResponseEntity.ok(inventoryService.releaseReservation(reservationId));
	}
	
	@GetMapping("/reservations/{reservationId}")
	public ResponseEntity<InventoryReservationResponse> getReservationById(@PathVariable Long reservationId){
		
		return ResponseEntity.ok(inventoryService.getReservationById(reservationId));
	}
	
	@GetMapping("/reservations/lookup")
	public ResponseEntity<InventoryReservationResponse> getReservationByOrderAndItem(
	        @RequestParam Long orderId,
	        @RequestParam Long restaurantId,
	        @RequestParam Long menuItemId) {

	    return ResponseEntity.ok(inventoryService.getReservationByOrderAndItem(orderId, restaurantId, menuItemId));
	}

}
