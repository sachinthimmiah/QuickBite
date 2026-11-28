package com.quickbite.inventory.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.quickbite.inventory.dto.AddStockRequest;
import com.quickbite.inventory.dto.CreateInventoryRequest;
import com.quickbite.inventory.dto.InventoryReservationResponse;
import com.quickbite.inventory.dto.InventoryResponse;
import com.quickbite.inventory.dto.ReserveStockRequest;
import com.quickbite.inventory.dto.UpdateInventoryRequest;
import com.quickbite.inventory.entity.Inventory;
import com.quickbite.inventory.entity.InventoryReservation;
import com.quickbite.inventory.entity.ReservationStatus;
import com.quickbite.inventory.exception.InvalidReservationStateException;
import com.quickbite.inventory.exception.InventoryAlreadyExistException;
import com.quickbite.inventory.exception.InventoryNotFoundException;
import com.quickbite.inventory.exception.OutOfStockException;
import com.quickbite.inventory.exception.ReservationNotFoundException;
import com.quickbite.inventory.exception.StockReservedException;
import com.quickbite.inventory.repository.InventoryRepository;
import com.quickbite.inventory.repository.InventoryReservationRepository;

import jakarta.transaction.Transactional;

@Service
public class InventoryService {
	
	private final InventoryRepository inventoryRepository;
	private final InventoryReservationRepository reservationRepository;

	public InventoryService(InventoryRepository inventoryRepository,InventoryReservationRepository reservationRepository) {
		super();
		this.inventoryRepository = inventoryRepository;
		this.reservationRepository=reservationRepository;
	}
	
	public InventoryResponse createInventory(CreateInventoryRequest request) {
		
		
		if(inventoryRepository.existsByRestaurantIdAndMenuItemId(request.getRestaurantId(), request.getMenuItemId())) {
			
			throw new InventoryAlreadyExistException("Inventory already exists for this menu item");
		}
		
		Inventory inventory=new Inventory();
		
		inventory.setRestaurantId(request.getRestaurantId());
		inventory.setMenuItemId(request.getMenuItemId());
		inventory.setReservedQuantity(0);
		inventory.setAvailableQuantity(request.getAvailableQuantity());
		inventory.setCreatedAt(LocalDateTime.now());
		inventory.setUpdatedAt(LocalDateTime.now());
		
		Inventory savedinventory=inventoryRepository.save(inventory);
		
		
		return mapToInventoryResponse(savedinventory);
	}

	private InventoryResponse mapToInventoryResponse(Inventory savedinven) {
		 
		
		InventoryResponse response=new InventoryResponse();
		
		response.setId(savedinven.getId());
		response.setRestaurantId(savedinven.getRestaurantId());
		
		response.setMenuItemId(savedinven.getMenuItemId());
		
		response.setAvailableQuantity(savedinven.getAvailableQuantity());
		response.setReservedQuantity(savedinven.getReservedQuantity());
		
		response.setCreatedAt(savedinven.getCreatedAt());
		
		response.setUpdatedAt(savedinven.getUpdatedAt());
		
		
		
		return response;
	}
	
	public InventoryResponse getInventoryById(Long id) {
		
		Inventory inventory=inventoryRepository.findById(id).orElseThrow(() ->
		new InventoryNotFoundException("inventory not found"));
		
		return mapToInventoryResponse(inventory);
	}
	
	public List<InventoryResponse> getInventoryByRestaurantId(long restaurantId){
		
		List<Inventory> inventories=inventoryRepository.findAllByRestaurantId(restaurantId);
		
		return inventories.stream().map(this::mapToInventoryResponse).toList();
	}

	public InventoryResponse updateInventory(Long id,UpdateInventoryRequest request) {
		
		Inventory inventory=inventoryRepository.findById(id).orElseThrow(()->
		new InventoryNotFoundException("not found"));
		
		inventory.setAvailableQuantity(request.getAvailableQuantity());
		inventory.setUpdatedAt(LocalDateTime.now());
		
		Inventory updatedInventory=inventoryRepository.save(inventory);
		
		return mapToInventoryResponse(updatedInventory);
	}
	
	public InventoryResponse addStock(Long id,AddStockRequest request) {
		
		
		Inventory inventory=inventoryRepository.findById(id).orElseThrow(()->
		new InventoryNotFoundException("not found"));
		
		inventory.setAvailableQuantity(request.getQuantity() + inventory.getAvailableQuantity());
		inventory.setUpdatedAt(LocalDateTime.now());
		
		Inventory updatedInventory=inventoryRepository.save(inventory);
		
		return mapToInventoryResponse(updatedInventory);
		
	}
	
	public boolean checkStockAvailablity(Long restaurantId,Long menuItemId,Integer requestQuantity) {
		
		 Inventory inventory=inventoryRepository.findByRestaurantIdAndMenuItemId(restaurantId, menuItemId).orElseThrow(()->
		 new InventoryNotFoundException("not found")
				 );
		 
		 if(inventory.getAvailableQuantity() < requestQuantity) {
			 throw new OutOfStockException("out of stock, available quantity is :" + inventory.getAvailableQuantity());
			 
			 
		 }
		  
		  return true;
	}
	
	//both operation need to success or rollback
	//one is atomic update of rows using reserveStock
	//and saving the reservation if one failes rollback
	@Transactional
	public InventoryReservationResponse reserveStock(ReserveStockRequest request) {
		
		if(reservationRepository.findByOrderIdAndRestaurantIdAndMenuItemId(request.getOrderId(),request.getRestaurantId(),request.getMenuItemId()).isPresent()) {
			throw new StockReservedException("stock is reserved");
		}
		
		
		int updatedrows =inventoryRepository.reserveStock(request.getRestaurantId(),request.getMenuItemId(), request.getQuantity(),LocalDateTime.now());
		
		
		if(updatedrows==0) {
			
			Inventory inventory=inventoryRepository.findByRestaurantIdAndMenuItemId(request.getRestaurantId(),request.getMenuItemId()).orElseThrow(()->
			new InventoryNotFoundException("Inventory not found"));
			
			
			throw new OutOfStockException("stock unavilable, available quantity: "+ inventory.getAvailableQuantity());
		}
		
		InventoryReservation reservation=new InventoryReservation();
		
		reservation.setRestaurantId(request.getRestaurantId());
		
		reservation.setMenuItemId(request.getMenuItemId());
		
		reservation.setOrderId(request.getOrderId());
		
		reservation.setQuantity(request.getQuantity());
		
		reservation.setStatus(ReservationStatus.RESERVED);
		
		reservation.setCreatedAt(LocalDateTime.now());
		
		InventoryReservation savedreservation=reservationRepository.save(reservation);
		
		
		return mapToInventoryReservationResponse(savedreservation);
		
		
	}
	
	
	public InventoryReservationResponse  getReservationByOrderAndItem(Long orderId,Long restaurantId,Long menuItemId) {
		
		
		InventoryReservation reservation=reservationRepository.findByOrderIdAndRestaurantIdAndMenuItemId(orderId, restaurantId, menuItemId).orElseThrow(()->
		new ReservationNotFoundException("reservation not found")
				);
		
		return mapToInventoryReservationResponse(reservation);
				
	}
	@Transactional
	public InventoryReservationResponse confirmReservation(Long reservationId) {
		
        InventoryReservation reservation=reservationRepository.findById(reservationId).orElseThrow(()->
        new ReservationNotFoundException("reservation not found"));
        
        if(reservation.getStatus()!=ReservationStatus.RESERVED) {
        	throw new InvalidReservationStateException("reservation cannotbe confirmed");
        }
        
        int updatedrows=reservationRepository.updateReservationStatus(reservationId,ReservationStatus.RESERVED, ReservationStatus.CONFIRMED);
        
        
        if(updatedrows!=1) {
        	throw new InvalidReservationStateException("reservation cannotbe confirmed");
        }
        
        int inventoryrows=inventoryRepository.confirmReservedStock(reservation.getRestaurantId(),reservation.getMenuItemId(),reservation.getQuantity(),LocalDateTime.now());
        
        if(inventoryrows!=1) {
        	throw new InvalidReservationStateException("reserved stock could not be confirmed");
     
        }
        
        //after updating the db through query it updates based on query , but java object loads the first loaded data so we need to change it 
        reservation.setStatus(ReservationStatus.CONFIRMED);
        
        return mapToInventoryReservationResponse(reservation);
	}
	
	@Transactional
	public InventoryReservationResponse releaseReservation(Long reservationId) {
		
		
		 InventoryReservation reservation=reservationRepository.findById(reservationId).orElseThrow(()->
	        new ReservationNotFoundException("reservation not found"));
	        
	        if(reservation.getStatus()!=ReservationStatus.RESERVED) {
	        	throw new InvalidReservationStateException("reservation cannot be released");
	        }
	        
	        int updatedrow=reservationRepository.updateReservationStatus(reservationId,ReservationStatus.RESERVED,ReservationStatus.RELEASED);
	        
	        
	        if(updatedrow!=1) {
	        	throw new InvalidReservationStateException("reservation cannotbe released");
	        }
	        
	        
	        int inventoryrow=inventoryRepository.releaseReservedStock(reservation.getRestaurantId(), reservation.getMenuItemId(),reservation.getQuantity(), LocalDateTime.now());
	        
	        
	        if(inventoryrow!=1) {
	        	throw new InvalidReservationStateException("reservation cannotbe released");
	        }
	        
	        reservation.setStatus(ReservationStatus.RELEASED);
	        
	        return mapToInventoryReservationResponse(reservation);
	        
	        
	}
	
	
	@Transactional
	public InventoryReservationResponse cancelConfirmedReservation(Long reservationId) {
		
		
		InventoryReservation reservation=reservationRepository.findById(reservationId).orElseThrow(()->
        new ReservationNotFoundException("reservation not found"));
        
        if(reservation.getStatus()!=ReservationStatus.CONFIRMED) {
        	throw new InvalidReservationStateException("only confirmed reservation can be released");
        }
        
        int updatedrow=reservationRepository.updateReservationStatus(reservationId,ReservationStatus.CONFIRMED,ReservationStatus.CANCELLED);
        
        if(updatedrow!=1) {
        	throw new InvalidReservationStateException("confirmed reservation cannotbe cancelled");
        }
        
        int inventoryrow=inventoryRepository.restoreConfirmedStock(reservation.getRestaurantId(),reservation.getMenuItemId(), reservation.getQuantity(),LocalDateTime.now());
        
        if(inventoryrow!=1) {
        	throw new InvalidReservationStateException("canfirmed inventory  cannot be restored");
        	
        }
        
        reservation.setStatus(ReservationStatus.CANCELLED);
        
        return mapToInventoryReservationResponse(reservation);
        
        
	}
	
	public InventoryReservationResponse getReservationById(Long reservationId) {
		
		
		InventoryReservation reservation=reservationRepository.findById(reservationId).orElseThrow(() -> 
		
		new ReservationNotFoundException("reservation not found "));
		
		return mapToInventoryReservationResponse(reservation);
	}

	private InventoryReservationResponse mapToInventoryReservationResponse(InventoryReservation savedreservation) {
		 
		
		InventoryReservationResponse response=new InventoryReservationResponse();
		
		response.setId(savedreservation.getId());
		response.setOrderId(savedreservation.getOrderId());
		response.setMenuItemId(savedreservation.getMenuItemId());
		response.setQuantity(savedreservation.getQuantity());
		response.setRestaurantId(savedreservation.getRestaurantId());
		response.setStatus(savedreservation.getStatus());
		response.setCreatedAt(savedreservation.getCreatedAt());
		
		
		
		return response;
	}
	
	
}
